package com.example.demo.recipe;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class RecipeController {
    private static final Logger log = LoggerFactory.getLogger(RecipeController.class);
    private static final String TOKEN_FORM = "tokenFormResep";
    private final RecipeRepository recipeRepo;
    private final FileStorageService fileStorage;

    public RecipeController(RecipeRepository recipeRepo, FileStorageService fileStorage) {
        this.recipeRepo = recipeRepo;
        this.fileStorage = fileStorage;
    }

    @GetMapping({"/create", "/recipes/create"})
    public String halamanTambah(HttpSession session, Model model) {
        if (ambilUserId(session) == null) {
            return "redirect:/login";
        }
        siapkanForm(session, model);
        return "recipe/create";
    }

    @PostMapping("/recipes/create")
    public String prosesTambahResep(
            @RequestParam(value = "title", defaultValue = "") String title,
            @RequestParam(value = "photo", required = false) MultipartFile photo,
            @RequestParam(value = "shortDescription", defaultValue = "") String shortDescription,
            @RequestParam(value = "instruction", defaultValue = "") String instruction,
            @RequestParam(value = "categoryIds", required = false) List<Integer> categoryIds,
            @RequestParam(value = "token", required = false) String token,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        //6 Ambil iduser dari session
        Integer idUser = ambilUserId(session);
        if (idUser == null) {
            return "redirect:/login";
        }
        periksaToken(session, token);

        String photoPathForDb = null;
        boolean tersimpan = false;
        try {
            validasiResep(title, shortDescription, instruction, categoryIds);

            //2 Validasi file foto (harus sesuai ketentuan)
            if (photo == null || photo.isEmpty()) {
                throw new IllegalArgumentException("Foto masakan wajib diunggah.");
            }
            photoPathForDb = fileStorage.simpanFoto(photo);
            recipeRepo.simpanResep(idUser, title.strip(), photoPathForDb, shortDescription.strip(),
                    instruction.strip(), categoryIds.stream().distinct().toList());
            tersimpan = true;

            redirectAttributes.addFlashAttribute("sukses", "Resep berhasil ditambahkan!");
            return "redirect:/recipes";
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("gagal", e.getMessage());
        } catch (IOException | DataAccessException e) {
            log.warn("Gagal menyimpan resep baru.", e);
            redirectAttributes.addFlashAttribute("gagal", "Resep gagal disimpan. Coba lagi.");
        } finally {
            if (!tersimpan) {
                fileStorage.bersihkanFotoBaru(photoPathForDb);
            }
        }
        return "redirect:/recipes/create";
    }

    @GetMapping("/recipes/{id}")
    public String detailResep(@PathVariable("id") int id, HttpServletRequest request,
                             Model model, RedirectAttributes redirectAttributes) {
        Map<String, Object> recipe = recipeRepo.cariResepById(id);
        if (recipe == null) {
            return resepTidakDitemukan(redirectAttributes);
        }
        HttpSession session = request.getSession(false);
        Integer idUser = ambilUserId(session);
        boolean pemilik = idUser != null && idUser.equals(recipe.get("idusr"));
        if (pemilik) {
            siapkanToken(session);
        }
        model.addAttribute("recipe", recipe);
        model.addAttribute("pemilik", pemilik);
        return "recipe/detail";
    }

    @GetMapping("/recipes/{id:\\d+}/edit")
    public String tampilFormEdit(@PathVariable("id") int id, HttpSession session, Model model,
                                 RedirectAttributes redirectAttributes) {
        Integer idUser = ambilUserId(session);
        if (idUser == null) {
            return "redirect:/login";
        }
        Map<String, Object> recipe = recipeRepo.cariResepById(id);
        if (recipe == null) {
            return resepTidakDitemukan(redirectAttributes);
        }
        periksaPemilik(recipe, idUser);
        model.addAttribute("recipe", recipe);
        siapkanForm(session, model);
        model.addAttribute("selectedCategories", recipeRepo.ambilCategoryIdsByResep(id));
        return "recipe/edit";
    }

    @PostMapping("/recipes/{id:\\d+}/edit")
    public String prosesEditResep(
            @PathVariable("id") int id,
            @RequestParam(value = "title", defaultValue = "") String title,
            @RequestParam(value = "photo", required = false) MultipartFile photo,
            @RequestParam(value = "shortDescription", defaultValue = "") String shortDescription,
            @RequestParam(value = "instruction", defaultValue = "") String instruction,
            @RequestParam(value = "categoryIds", required = false) List<Integer> categoryIds,
            @RequestParam(value = "token", required = false) String token,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        Integer idUser = ambilUserId(session);
        if (idUser == null) {
            return "redirect:/login";
        }
        periksaToken(session, token);
        Map<String, Object> existing = recipeRepo.cariResepById(id);
        if (existing == null) {
            return resepTidakDitemukan(redirectAttributes);
        }
        periksaPemilik(existing, idUser);

        String photoPathForDb = null;
        boolean tersimpan = false;
        try {
            validasiResep(title, shortDescription, instruction, categoryIds);

            //jika user mengunggah foto baru, otomatis simpan foto baru dan hapus foto lama
            if (photo != null && !photo.isEmpty()) {
                photoPathForDb = fileStorage.simpanFoto(photo);
            }
            if (!recipeRepo.updateResep(id, idUser, title.strip(), photoPathForDb, shortDescription.strip(),
                    instruction.strip(), categoryIds.stream().distinct().toList())) {
                return resepTidakDitemukan(redirectAttributes);
            }
            tersimpan = true;

            //menghapus file fisik foto lama jika ada
            if (photoPathForDb != null && !fileStorage.bersihkanFoto()) {
                redirectAttributes.addFlashAttribute("gagal", "Resep diperbarui. Pembersihan foto lama tertunda.");
            } else {
                redirectAttributes.addFlashAttribute("sukses", "Resep berhasil diperbarui!");
            }
            return "redirect:/recipes/" + id;
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("gagal", e.getMessage());
        } catch (IOException | DataAccessException e) {
            log.warn("Gagal memperbarui resep.", e);
            redirectAttributes.addFlashAttribute("gagal", "Resep gagal diperbarui. Coba lagi.");
        } finally {
            if (!tersimpan) {
                fileStorage.bersihkanFotoBaru(photoPathForDb);
            }
        }
        return "redirect:/recipes/" + id + "/edit";
    }

    @PostMapping("/recipes/{id:\\d+}/delete")
    public String prosesHapusResep(@PathVariable("id") int id,
                                   @RequestParam(value = "token", required = false) String token,
                                   HttpSession session, RedirectAttributes redirectAttributes) {
        Integer idUser = ambilUserId(session);
        if (idUser == null) {
            return "redirect:/login";
        }
        periksaToken(session, token);
        Map<String, Object> existing = recipeRepo.cariResepById(id);
        if (existing == null) {
            return resepTidakDitemukan(redirectAttributes);
        }
        periksaPemilik(existing, idUser);

        try {
            if (!recipeRepo.hapusResep(id, idUser)) {
                return resepTidakDitemukan(redirectAttributes);
            }
            if (fileStorage.bersihkanFoto()) {
                redirectAttributes.addFlashAttribute("sukses", "Resep berhasil dihapus.");
            } else {
                redirectAttributes.addFlashAttribute("gagal", "Resep terhapus. Pembersihan foto tertunda.");
            }
            return "redirect:/recipes";
        } catch (IOException | DataAccessException e) {
            log.warn("Gagal menghapus resep.", e);
            redirectAttributes.addFlashAttribute("gagal", "Resep gagal dihapus. Coba lagi.");
            return "redirect:/recipes/" + id;
        }
    }

    private Integer ambilUserId(HttpSession session) {
        return session != null && session.getAttribute("loggedInUser") instanceof Integer idUser ? idUser : null;
    }

    private void siapkanForm(HttpSession session, Model model) {
        siapkanToken(session);
        model.addAttribute("categories", recipeRepo.daftarSemuaKategori());
        model.addAttribute("batasFotoDalamByte", fileStorage.batasFotoDalamByte());
    }

    private void siapkanToken(HttpSession session) {
        synchronized (session) {
            if (!(session.getAttribute(TOKEN_FORM) instanceof String)) {
                session.setAttribute(TOKEN_FORM, UUID.randomUUID().toString());
            }
        }
    }

    private void periksaToken(HttpSession session, String token) {
        if (!(session.getAttribute(TOKEN_FORM) instanceof String tokenAsli) || !tokenAsli.equals(token)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    private void periksaPemilik(Map<String, Object> recipe, Integer idUser) {
        if (!idUser.equals(recipe.get("idusr"))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    private String resepTidakDitemukan(RedirectAttributes redirectAttributes) {
        redirectAttributes.addFlashAttribute("gagal", "Resep tidak ditemukan.");
        return "redirect:/recipes";
    }

    private void validasiResep(String title, String shortDescription, String instruction, List<Integer> categoryIds) {
        //1 Validasi minimal 1 kategori
        if (categoryIds == null || categoryIds.isEmpty()) {
            throw new IllegalArgumentException("Pilih minimal 1 kategori.");
        }

        String judul = title.strip();
        if (judul.isEmpty() || judul.codePointCount(0, judul.length()) > 50) {
            throw new IllegalArgumentException("Judul wajib diisi dan maksimal 50 karakter.");
        }
        String deskripsi = shortDescription.strip();
        if (deskripsi.isEmpty() || deskripsi.codePointCount(0, deskripsi.length()) > 100) {
            throw new IllegalArgumentException("Deskripsi wajib diisi dan maksimal 100 karakter.");
        }
        if (instruction.isBlank()) {
            throw new IllegalArgumentException("Instruksi resep wajib diisi.");
        }
        if (!recipeRepo.semuaKategoriAda(categoryIds)) {
            throw new IllegalArgumentException("Kategori yang dipilih sudah tidak tersedia.");
        }
    }
}
