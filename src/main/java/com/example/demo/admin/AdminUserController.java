package com.example.demo.admin;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.util.UUID;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/users")
public class AdminUserController {
    private final AdminRepository repository;

    public AdminUserController(AdminRepository repository) {
        this.repository = repository;
    }

    @GetMapping
    public String daftar(@RequestParam(defaultValue = "") String cari, @RequestParam(defaultValue = "username") String urut, @RequestParam(defaultValue = "asc") String arah, @RequestParam(defaultValue = "1") int halaman, Model model) {
        cari = cari.strip();
        urut = "full_name".equals(urut) ? "full_name" : "username";
        arah = "desc".equalsIgnoreCase(arah) ? "desc" : "asc";
        int totalHalaman = repository.halamanPengguna(cari);

        //Kalau hasil pencarian tinggal satu halaman, kembali ke halaman itu.
        halaman = Math.max(1, Math.min(halaman, totalHalaman));

        model.addAttribute("pengguna", repository.daftarPengguna(cari, urut, arah, halaman));
        model.addAttribute("cari", cari);
        model.addAttribute("urut", urut);
        model.addAttribute("arah", arah);
        model.addAttribute("halaman", halaman);
        model.addAttribute("totalHalaman", totalHalaman);
        return "admin/admin";    
    }

    @PostMapping("/{idusr}/hapus")
    public String hapus(@PathVariable int idusr, RedirectAttributes pesan) {

        //Resep ikut terhapus di database. File fotonya dihapus sesudah transaksi selesai.
        try {
            if (!repository.hapusAkun(idusr)) {
                pesan.addFlashAttribute("gagal", "Akun tidak ditemukan atau merupakan akun Admin.");
            } else if (repository.bersihkanFoto()) {
                pesan.addFlashAttribute("sukses", "Akun pengguna beserta resep dan fotonya sudah dihapus.");
            } else {
                pesan.addFlashAttribute("gagal", "Akun dan resep terhapus. Periksa izin folder foto. " + "Aplikasi akan mencoba membersihkan sisa file saat dijalankan kembali.");
            }
        } catch (IOException e) {
            pesan.addFlashAttribute("gagal", "Akun masih tersimpan. Periksa path foto dan izin folder upload.");
        }
        return "redirect:/admin/users";
    }
}

//Kedua controller Admin memakai pemeriksaan sesi yang sama.
@Aspect
@Component
@EnableAspectJAutoProxy
class AksesAdmin {
    private final AdminRepository repository;
    private final HttpServletRequest request;

    AksesAdmin(AdminRepository repository, HttpServletRequest request) {
        this.repository = repository;
        this.request = request;
    }

    @Around("execution(public * com.example.demo.admin.Admin*Controller.*(..))")
    public Object periksa(ProceedingJoinPoint aksi) throws Throwable {
        HttpSession sesi = request.getSession(false);
        if (sesi == null || !(sesi.getAttribute("loggedInUser") instanceof Integer idusr)) {
            return "redirect:/login";
        }
        if (!repository.adalahAdmin(idusr)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        //Form tambah dan hapus harus membawa token dari sesi yang membukanya.
        synchronized (sesi) {
            String token = (String) sesi.getAttribute("tokenFormAdmin");
            if ("POST".equals(request.getMethod())) {
                if (token == null || !token.equals(request.getParameter("token"))) {
                    throw new ResponseStatusException(HttpStatus.FORBIDDEN);
                }
            } else if (token == null) {
                sesi.setAttribute("tokenFormAdmin", UUID.randomUUID().toString());
            }
        }
        return aksi.proceed();
    }
}
