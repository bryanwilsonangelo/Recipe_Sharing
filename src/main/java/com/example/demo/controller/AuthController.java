package com.example.demo.controller;

import java.nio.charset.StandardCharsets;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.example.demo.user.User;
import com.example.demo.repository.AuthRepository;

import jakarta.servlet.http.HttpSession;

@Controller
public class AuthController {

    @Autowired
    private AuthRepository authRepository;

    private final BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @GetMapping("/register")
    public String showRegisterForm(HttpSession session) {
        if (session.getAttribute("loggedInUser") != null) {
            return "redirect:/";
        }
        return "auth/register";
    }

    @PostMapping("/register")
    public String processRegister(
            @RequestParam("fullName") String fullName,
            @RequestParam("username") String username,
            @RequestParam("password") String password,
            @RequestParam("confirmPassword") String confirmPassword,
            Model model,
            RedirectAttributes redirectAttributes) {

        String cleanFullName = fullName == null ? "" : fullName.trim();
        String cleanUsername = username == null ? "" : username.trim();

        if (cleanFullName.isEmpty() || cleanUsername.isEmpty() || password == null || password.isEmpty()) {
            model.addAttribute("error", "Semua kolom wajib diisi.");
            model.addAttribute("fullName", cleanFullName);
            model.addAttribute("username", cleanUsername);
            return "auth/register";
        }

        if (cleanFullName.length() > 50) {
            model.addAttribute("error", "Nama lengkap maksimal 50 karakter.");
            model.addAttribute("fullName", cleanFullName);
            model.addAttribute("username", cleanUsername);
            return "auth/register";
        }

        if (cleanUsername.length() < 4 || cleanUsername.length() > 50 || cleanUsername.contains(" ")) {
            model.addAttribute("error", "Username harus 4-50 karakter dan tidak boleh mengandung spasi.");
            model.addAttribute("fullName", cleanFullName);
            model.addAttribute("username", cleanUsername);
            return "auth/register";
        }

        if (password.length() < 6) {
            model.addAttribute("error", "Password minimal 6 karakter.");
            model.addAttribute("fullName", cleanFullName);
            model.addAttribute("username", cleanUsername);
            return "auth/register";
        }

        if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
            model.addAttribute("error", "Password maksimal 72 byte.");
            model.addAttribute("fullName", cleanFullName);
            model.addAttribute("username", cleanUsername);
            return "auth/register";
        }

        if (!password.equals(confirmPassword)) {
            model.addAttribute("error", "Konfirmasi password tidak cocok.");
            model.addAttribute("fullName", cleanFullName);
            model.addAttribute("username", cleanUsername);
            return "auth/register";
        }

        if (authRepository.existsByUsername(cleanUsername)) {
            model.addAttribute("error", "Username sudah digunakan, silakan pilih username lain.");
            model.addAttribute("fullName", cleanFullName);
            return "auth/register";
        }

        String hashedPassword = passwordEncoder.encode(password);
        authRepository.saveUser(cleanUsername, cleanFullName, hashedPassword);

        redirectAttributes.addFlashAttribute("success", "Registrasi berhasil! Silakan login.");
        return "redirect:/login";
    }

    @GetMapping("/login")
    public String showLoginForm(HttpSession session) {
        if (session.getAttribute("loggedInUser") != null) {
            return "redirect:/";
        }
        return "auth/login";
    }

    @PostMapping("/login")
    public String processLogin(
            @RequestParam("username") String username,
            @RequestParam("password") String password,
            HttpSession session,
            Model model) {

        String cleanUsername = username == null ? "" : username.trim();

        if (cleanUsername.isEmpty() || password == null || password.isEmpty()) {
            model.addAttribute("error", "Username dan password wajib diisi.");
            return "auth/login";
        }

        User user = authRepository.findByUsername(cleanUsername);

        if (user == null || password.getBytes(StandardCharsets.UTF_8).length > 72
                || !passwordEncoder.matches(password, user.getPassword())) {
            model.addAttribute("error", "Username atau password salah.");
            model.addAttribute("username", cleanUsername);
            return "auth/login";
        }

        // Simpan ID user bertipe int ke session
        session.setAttribute("loggedInUser", user.getIdusr());
        session.setAttribute("loggedInRole", user.getRole());
        session.setAttribute("loggedInFullName", user.getFullName());

        if ("ADMIN".equals(user.getRole())) {
            return "redirect:/admin/users";
        }
        return "redirect:/";
    }

    @GetMapping("/logout")
    public String logout(HttpSession session) {
        session.invalidate();
        return "redirect:/";
    }
}