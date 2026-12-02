package com.example.demo.explore;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.stereotype.Repository;

@Repository
public class RecipeSearchRepository {

    private final JdbcTemplate jdbc;

    public RecipeSearchRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    //Potongan SQL beserta nilai yang akan mengisi tanda tanya (?)
    private record Filter(String sql, List<Object> args) {}

    private Filter buildFilter(String keyword, List<Integer> categoryIds) {
        StringBuilder sql = new StringBuilder(" WHERE 1=1");
        List<Object> args = new ArrayList<>();

        //pencarian teks pada judul / deskripsi singkat.
        if (keyword != null && !keyword.isBlank()) {
            sql.append(" AND (r.title ILIKE ? OR r.short_description ILIKE ?)");
            String pattern = "%" + escapeLike(keyword.trim()) + "%";
            args.add(pattern);
            args.add(pattern);
        }

        // Filter kategori dengan logika > resep harus punya semua kategori yang dipilih.
        // hanya memilih resep yang jumlah kategori cocoknya sama dengan jumlah yang dipilih.
        if (categoryIds != null && !categoryIds.isEmpty()) {
            String marks = String.join(",", Collections.nCopies(categoryIds.size(), "?"));
            sql.append(" AND r.idrec IN (")
               .append("SELECT rc.idrec FROM recipes_categories rc ")
               .append("WHERE rc.idcat IN (").append(marks).append(") ")
               .append("GROUP BY rc.idrec ")
               .append("HAVING COUNT(DISTINCT rc.idcat) = ?)");
            args.addAll(categoryIds);
            args.add(categoryIds.size());
        }
        return new Filter(sql.toString(), args);
    }

    private String escapeLike(String s) {
        return s.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }

    private String orderBy(String sort) {
        return switch (sort == null ? "" : sort) {
            case "oldest" -> " ORDER BY r.created_at ASC, r.idrec ASC";
            case "title" -> " ORDER BY LOWER(r.title) ASC, r.idrec ASC";
            default -> " ORDER BY r.created_at DESC, r.idrec DESC";   // "newest"
        };
    }

    //mengambil halaman resep sesuai pencarian, filter, dan urutan
    public List<RecipeCard> search(String keyword, List<Integer> categoryIds, String sort, int limit, int offset) {
        Filter f = buildFilter(keyword, categoryIds);

        String sql = "SELECT r.idrec, r.title, r.short_description, r.photo_path, r.created_at, "
                   + "u.full_name AS author_name "
                   + "FROM recipes r JOIN users u ON u.idusr = r.idusr"
                   + f.sql() + orderBy(sort) + " LIMIT ? OFFSET ?";

        List<Object> args = new ArrayList<>(f.args());
        args.add(limit);
        args.add(offset);

        List<RecipeCard> recipes = jdbc.query(sql, (rs, i) -> new RecipeCard(
                rs.getInt("idrec"),
                rs.getString("title"),
                rs.getString("short_description"),
                rs.getString("photo_path"),
                rs.getString("author_name"),
                rs.getTimestamp("created_at").toLocalDateTime(),
                new ArrayList<>()), args.toArray());

        if (!recipes.isEmpty()) {
            attachCategories(recipes);
        }
        return recipes;
    }

    //total banyaknya resep yang cocok dan berguna untuk jumlah halaman
    public int count(String keyword, List<Integer> categoryIds) {
        Filter f = buildFilter(keyword, categoryIds);
        Integer total = jdbc.queryForObject(
                "SELECT COUNT(*) FROM recipes r" + f.sql(), Integer.class, f.args().toArray());
        return total == null ? 0 : total;
    }

    //menampilkan semua kategori untuk checkbox
    public List<CategoryTag> findAllCategories() {
        return jdbc.query("SELECT idcat, name FROM categories ORDER BY lower(name), idcat",
                (rs, i) -> new CategoryTag(rs.getInt("idcat"), rs.getString("name")));
    }

    //mengisi kategori untuk semua resep di halaman ini dengan hanya menggunaka 1 query
    private void attachCategories(List<RecipeCard> recipes) {
        Map<Integer, RecipeCard> byId = new HashMap<>();
        for (RecipeCard r : recipes) {
            byId.put(r.id(), r);
        }
        String marks = String.join(",", Collections.nCopies(byId.size(), "?"));
        String sql = "SELECT rc.idrec, c.idcat, c.name "
                   + "FROM recipes_categories rc JOIN categories c ON c.idcat = rc.idcat "
                   + "WHERE rc.idrec IN (" + marks + ") ORDER BY lower(c.name)";

        jdbc.query(sql,
                (RowCallbackHandler) rs -> byId.get(rs.getInt("idrec")).categories()
                        .add(new CategoryTag(rs.getInt("idcat"), rs.getString("name"))),
                byId.keySet().toArray());
    }
}
