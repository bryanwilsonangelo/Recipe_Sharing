package com.example.demo.recipe;

import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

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

    @Transactional
    public Integer simpanResep(int idUser, String title, String photoPath, String shortDesc, String instruction, List<Integer> categoryIds) {
        String sqlResep = """
            INSERT INTO recipes (iduser, title, photo_path, short_description, instruction, created_at)
            VALUES (?, ?, ?, ?, ?, CURRENT_TIMESTAMP)
            RETURNING idrec
            """;

        Integer idRec = jdbc.queryForObject(sqlResep, Integer.class, idUser, title, photoPath, shortDesc, instruction);

        if (idRec != null && categoryIds != null) {
            String sqlKategori = "INSERT INTO recipes_categories (idrec, idcat) VALUES (?, ?)";
            for (Integer idCat : categoryIds) {
                jdbc.update(sqlKategori, idRec, idCat);
            }
        }
        return idRec;
    }
}