package com.example.demo.config;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import com.example.demo.user.User;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String uri = request.getRequestURI();
        HttpSession session = request.getSession(false);
        User loggedInUser = (session != null) ? (User) session.getAttribute("loggedInUser") : null;

        // 1. Halaman khusus ADMIN
        if (uri.startsWith("/admin")) {
            if (loggedInUser == null) {
                response.sendRedirect("/login");
                return false;
            }
            if (!"ADMIN".equals(loggedInUser.getRole())) {
                response.sendRedirect("/?error=unauthorized");
                return false;
            }
        }

        // 2. Halaman/aksi resep yang wajib login
        if (uri.startsWith("/recipes/create") || uri.startsWith("/recipes/edit") || uri.startsWith("/recipes/delete")) {
            if (loggedInUser == null) {
                response.sendRedirect("/login");
                return false;
            }
        }

        return true;
    }
}