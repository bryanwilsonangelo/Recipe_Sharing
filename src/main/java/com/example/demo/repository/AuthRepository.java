package com.example.demo.repository;

import java.sql.ResultSet;
import java.sql.SQLException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import com.example.demo.user.User;

@Repository
public class AuthRepository {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private User mapRowToUser(ResultSet rs, int rowNum) throws SQLException {
        return new User(
            rs.getInt("idusr"),
            rs.getString("username"),
            rs.getString("full_name"),
            rs.getString("password"),
            rs.getString("role")
        );
    }

    public User findByUsername(String username) {
        String sql = "SELECT idusr, username, full_name, password, role FROM users WHERE username = ?";
        try {
            return jdbcTemplate.queryForObject(sql, this::mapRowToUser, username);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    public User findById(int idusr) {
        String sql = "SELECT idusr, username, full_name, password, role FROM users WHERE idusr = ?";
        try {
            return jdbcTemplate.queryForObject(sql, this::mapRowToUser, idusr);
        } catch (EmptyResultDataAccessException e) {
            return null;
        }
    }

    public boolean existsByUsername(String username) {
        String sql = "SELECT COUNT(*) FROM users WHERE LOWER(username) = LOWER(?)";
        Integer count = jdbcTemplate.queryForObject(sql, Integer.class, username);
        return count != null && count > 0;
    }

    public void saveUser(String username, String fullName, String passwordHash) {
        String sql = "INSERT INTO users (username, full_name, password, role) VALUES (?, ?, ?, 'USER')";
        jdbcTemplate.update(sql, username, fullName, passwordHash);
    }
}