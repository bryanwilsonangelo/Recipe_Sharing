package com.example.demo.recipe;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import jakarta.servlet.http.HttpSession;



@Controller
public class RecipeController {
    private final RecipeRepository recipeRepo;
    private static final String UPLOAD_DIR = "uploads";

    public RecipeController(RecipeRepository recipeRepo) {
        this.recipeRepo = recipeRepo;
    }

    @GetMapping("/create")
    public String halamanTambah(Model model) {
        model.addAttribute("categories", recipeRepo.daftarSemuaKategori());
        return "recipe/create";
    }

    @PostMapping("/recipes/create")
    public String prosesTambahResep(
            @RequestParam("title") String title,
            @RequestParam("photo") MultipartFile photo,
            @RequestParam("shortDescription") String shortDescription,
            @RequestParam("instruction") String instruction,
            @RequestParam(value = "categoryIds", required = false) List<Integer> categoryIds,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        //1 Validasi minimal 1 kategori
        if (categoryIds == null || categoryIds.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Pilih minimal 1 kategori.");
            return "redirect:/recipes/create";
        }

        //2 Validasi file foto (harus sesuai ketentuan)
        if (photo == null || photo.isEmpty()) {
            redirectAttributes.addFlashAttribute("error", "Foto masakan wajib diunggah.");
            return "redirect:/recipes/create";
        }

        String contentType = photo.getContentType();
        if (contentType == null || (!contentType.equals("image/jpeg") && !contentType.equals("image/png"))) {
            redirectAttributes.addFlashAttribute("error", "Format foto harus JPG atau PNG.");
            return "redirect:/recipes/create";
        }

        try {
            //3 Siapkan folder fisik 'uploads' jika belum ada
            Path uploadPath = Paths.get(UPLOAD_DIR);
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            //4 Buat nama file unik & simpan file fisik
            String originalName = photo.getOriginalFilename() != null ? photo.getOriginalFilename() : "foto.jpg";
            String sanitizedName = originalName.replaceAll("[^a-zA-Z0-9.\\-_]", "_");
            String uniqueFileName = UUID.randomUUID() + "_" + sanitizedName;

            Path filePath = uploadPath.resolve(uniqueFileName);
            Files.copy(photo.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

            //5 Format photo_path wajib 'uploads/nama-file'
            String photoPathForDb = "uploads/" + uniqueFileName;

            //6 Ambil iduser dari session
            Object sessionUserId = session.getAttribute("userId");
            int idUser = (sessionUserId instanceof Integer) ? (Integer) sessionUserId : 1;

            recipeRepo.simpanResep(idUser, title.trim(), photoPathForDb, shortDescription.trim(), instruction.trim(), categoryIds);

            redirectAttributes.addFlashAttribute("success", "Resep berhasil ditambahkan!");
            return "redirect:/recipes";

        } catch (IOException e) {
            redirectAttributes.addFlashAttribute("error", "Gagal mengunggah foto: " + e.getMessage());
            return "redirect:/recipes/create";
        }
    }
}