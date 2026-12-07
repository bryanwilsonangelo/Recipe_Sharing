package com.example.demo.recipe;

import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class RecipeRepository {
    private final JdbcTemplate jdbc;

    public RecipeRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @SuppressWarnings("rawtypes")
    public List daftarSemuaKategori() {
        String sql = "SELECT idcat, name FROM categories ORDER BY lower(name) ASC, idcat ASC";
        return jdbc.queryForList(sql);
    }
}