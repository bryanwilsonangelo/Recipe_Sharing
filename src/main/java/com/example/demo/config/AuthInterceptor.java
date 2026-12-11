package com.example.demo.config;

import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

@Component
public class AuthInterceptor implements HandlerInterceptor {

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        String uri = request.getRequestURI();
        HttpSession session = request.getSession(false);

        Integer loggedInUser = (session != null) ? (Integer) session.getAttribute("loggedInUser") : null;
        String role = (session != null) ? (String) session.getAttribute("loggedInRole") : null;

        // 1. Halaman khusus ADMIN
        if (uri.startsWith("/admin")) {
            if (loggedInUser == null) {
                response.sendRedirect("/login");
                return false;
            }
            if (!"ADMIN".equals(role)) {
                response.sendRedirect("/?error=unauthorized");
                return false;
            }
        }

        // 2. Halaman/aksi resep yang wajib login
        if (uri.equals("/create") || uri.equals("/recipes/create") || uri.endsWith("/edit") || uri.endsWith("/delete")) {
            if (loggedInUser == null) {
                response.sendRedirect("/login");
                return false;
            }
        }

        return true;
    }
}