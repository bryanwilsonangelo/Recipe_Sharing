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
            INSERT INTO recipes (idusr, title, photo_path, short_description, instruction, created_at)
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

    public List< Map<String, Object> > daftarSemuaResep() {
        String sql = """
            SELECT r.idrec, r.title, r.photo_path, r.short_description, r.created_at, COALESCE(STRING_AGG(c.name, ', ' ORDER BY lower(c.name)), '-') AS categories
            FROM recipes r
            LEFT JOIN recipes_categories rc ON r.idrec = rc.idrec
            LEFT JOIN categories c ON rc.idcat = c.idcat
            GROUP BY r.idrec, r.title, r.photo_path, r.short_description, r.created_at
            ORDER BY r.created_at DESC, r.idrec DESC
            """;
        return jdbc.queryForList(sql);
    }

    public Map<String, Object> cariResepById(int idRec) {
        String sql = """
            SELECT r.idrec, r.idusr, r.title, r.photo_path, r.short_description, r.instruction, r.created_at,
                   COALESCE(STRING_AGG(c.name, ', ' ORDER BY lower(c.name)), '-') AS categories
            FROM recipes r
            LEFT JOIN recipes_categories rc ON r.idrec = rc.idrec
            LEFT JOIN categories c ON rc.idcat = c.idcat
            WHERE r.idrec = ?
            GROUP BY r.idrec, r.idusr, r.title, r.photo_path, r.short_description, r.instruction, r.created_at
            """;
        var hasil = jdbc.queryForList(sql, idRec);
        return hasil.isEmpty() ? null : hasil.get(0);
    }

    public List< Integer > ambilCategoryIdsByResep(int idRec) {
        String sql = "SELECT idcat FROM recipes_categories WHERE idrec = ?";
        return jdbc.queryForList(sql, Integer.class, idRec);
    }

    //update resep
    @Transactional
    public void updateResep(int idRec, String title, String photoPath, String shortDesc, String instruction, List< Integer > categoryIds) {
        String sqlUpdate = """
            UPDATE recipes
            SET title = ?, photo_path = ?, short_description = ?, instruction = ?
            WHERE idrec = ?
            """;
        jdbc.update(sqlUpdate, title, photoPath, shortDesc, instruction, idRec);

        //mereset kategori lama lalu isi kategori yang baru dipilih
        jdbc.update("DELETE FROM recipes_categories WHERE idrec = ?", idRec);
        if (categoryIds != null) {
            String sqlKategori = "INSERT INTO recipes_categories (idrec, idcat) VALUES (?, ?)";
            for (Integer idCat : categoryIds) {
                jdbc.update(sqlKategori, idRec, idCat);
            }
        }
    }

    //hapus resep
    @Transactional
    public void hapusResep(int idRec) {
        jdbc.update("DELETE FROM recipes_categories WHERE idrec = ?", idRec);
        jdbc.update("DELETE FROM recipes WHERE idrec = ?", idRec);
    }
}