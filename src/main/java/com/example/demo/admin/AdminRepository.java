package com.example.demo.admin;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import static java.nio.file.LinkOption.NOFOLLOW_LINKS;
import static java.nio.file.StandardOpenOption.CREATE;
import static java.nio.file.StandardOpenOption.WRITE;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class AdminRepository {
    private static final int PER_HALAMAN = 2;
    private static final String PENGGUNA = " FROM users WHERE strpos(lower(username), lower(?)) > 0" + " OR strpos(lower(full_name), lower(?)) > 0";
    private static final String KATEGORI = " FROM categories WHERE strpos(lower(name), lower(?)) > 0";
    private final JdbcTemplate jdbc;
    private final Path folderFoto;
    private final Path folderPenanda;

    public AdminRepository(JdbcTemplate jdbc, @Value("${app.upload-dir:uploads}") String lokasi) {
        this.jdbc = jdbc;
        folderFoto = Path.of(lokasi).toAbsolutePath().normalize();
        folderPenanda = folderFoto.resolveSibling("." + folderFoto.getFileName() + "-hapus");
        bersihkanFoto();
    }

    public boolean adalahAdmin(int idusr) {
        String sql = "SELECT COUNT(*) FROM users WHERE idusr = ? AND role = 'ADMIN'";
        return jdbc.queryForObject(sql, Integer.class, idusr) == 1;
    }

    public int halamanPengguna(String cari) {
        return jumlahHalaman(PENGGUNA, cari, cari);
    }

    public int halamanKategori(String cari) {
        return jumlahHalaman(KATEGORI, cari);
    }

    private int jumlahHalaman(String sumber, Object... kataKunci) {
        int jumlah = jdbc.queryForObject("SELECT COUNT(*)" + sumber, Integer.class, kataKunci);
        return Math.max(1, (int) Math.ceil((double) jumlah / PER_HALAMAN));
    }

    public List<Map<String, Object>> daftarPengguna(String cari, String urut, String arah, int halaman) {
        //Memilih nama kolom dari dua pilihan di form. Kata pencarian tetap memakai parameter.
        String kolom = "full_name".equals(urut) ? "full_name" : "username";
        String sql = "SELECT idusr, username, full_name, role" + PENGGUNA
                + " ORDER BY lower(" + kolom + ") " + arahSql(arah) + ", idusr LIMIT ? OFFSET ?";
        return jdbc.queryForList(sql, cari, cari, PER_HALAMAN, (halaman - 1) * PER_HALAMAN);
    }

    public List<Map<String, Object>> daftarKategori(String cari, String arah, int halaman) {
        String sql = "SELECT idcat, name" + KATEGORI + " ORDER BY lower(name) " + arahSql(arah)
                + ", idcat LIMIT ? OFFSET ?";
        return jdbc.queryForList(sql, cari, PER_HALAMAN, (halaman - 1) * PER_HALAMAN);
    }

    private String arahSql(String arah) {
        return "desc".equalsIgnoreCase(arah) ? "DESC" : "ASC";
    }

    @Transactional
    public boolean tambahKategori(String nama) {
        //Menunggu transaksi lain agar, Contoh : “Pedas” dan “pedas” tidak masuk bersamaan.
        jdbc.execute("LOCK TABLE categories IN SHARE ROW EXCLUSIVE MODE");
        String sql = """
                INSERT INTO categories (name)
                SELECT ? WHERE NOT EXISTS (SELECT 1 FROM categories WHERE lower(trim(name)) = lower(?))
                """;
        return jdbc.update(sql, nama, nama) == 1;
    }

    public boolean hapusKategori(int idcat) {
        //Foreign key melepas kategori dari resep saat kategori dihapus.
        return jdbc.update("DELETE FROM categories WHERE idcat = ?", idcat) == 1;
    }

    public List<Map<String, Object>> statistikKategori() {
        //Lef Join ikut menampilkan kategori yang jumlah resepnya masih nol.
        return jdbc.queryForList("""
                SELECT c.name, COUNT(rc.idrec) AS jumlah
                FROM categories c LEFT JOIN recipes_categories rc ON rc.idcat = c.idcat
                GROUP BY c.idcat, c.name ORDER BY jumlah DESC, lower(c.name), c.idcat
                """);
    }

    @Transactional(rollbackFor = IOException.class)
    public boolean hapusAkun(int idusr) throws IOException {
        String akun = "SELECT idusr FROM users WHERE idusr = ? AND role = 'USER' FOR UPDATE";
        if (jdbc.queryForList(akun, Integer.class, idusr).isEmpty()) {
            return false;
        }
        //Mengambil nama file sebelum cascade menghapus resep pengguna
        String sql = "SELECT photo_path FROM recipes WHERE idusr = ? AND photo_path IS NOT NULL FOR UPDATE";
        for (String path : jdbc.queryForList(sql, String.class, idusr)) {
            if (!path.isBlank()) {
                tandaiFoto(path);
            }
        }
        jdbc.update("DELETE FROM users WHERE idusr = ?", idusr);
        return true;
    }

    private void tandaiFoto(String path) throws IOException {
        String[] bagian = path.split("/", -1);
        if (bagian.length != 2 || !bagian[0].equals("uploads")) {
            throw new IOException("Path foto harus berupa uploads/nama-file.");
        }
        periksaFolder();
        String nama = bagian[1];
        if (nama.isBlank() || nama.equals(".") || nama.equals("..") || nama.contains("\\") || nama.contains(":")) {
            throw new IOException("Nama foto tidak valid.");
        }
        if (adaFoto(nama)) {
            Files.createDirectories(folderPenanda);
            //Nama file penanda sama dengan nama foto yang akan dihapus
            Files.writeString(folderPenanda.resolve(nama), "", CREATE, WRITE, NOFOLLOW_LINKS);
        }
    }

    private void periksaFolder() throws IOException {
        if (Files.isSymbolicLink(folderFoto) || Files.isSymbolicLink(folderPenanda)) {
            throw new IOException("Periksa lokasi folder foto.");
        }
    }

    private boolean adaFoto(String nama) throws IOException {
        Path foto = folderFoto.resolve(nama);
        if (Files.notExists(foto, NOFOLLOW_LINKS)) {
            return false;
        }
        if (!Files.isRegularFile(foto, NOFOLLOW_LINKS)) {
            throw new IOException("Path foto harus mengarah ke file biasa.");
        }
        return true;
    }

    public synchronized boolean bersihkanFoto() {
        if (Files.notExists(folderPenanda, NOFOLLOW_LINKS)) {
            return true;
        }
        try {
            periksaFolder();
            String sql = "SELECT COUNT(*) FROM recipes WHERE photo_path = ?";
            try (DirectoryStream<Path> daftar = Files.newDirectoryStream(folderPenanda)) {
                for (Path penanda : daftar) {
                    String nama = penanda.getFileName().toString();
                    int pemakai = jdbc.queryForObject(sql, Integer.class, "uploads/" + nama);
                    if (pemakai > 0) {
                        continue; //Jika ada resep lain yang masih memakai foto ini
                    }
                    if (adaFoto(nama)) {
                        Files.deleteIfExists(folderFoto.resolve(nama));
                    }
                    Files.deleteIfExists(penanda);
                }
            }
            return true;
        } catch (IOException | DataAccessException e) {
            System.err.println("Penghapusan foto tertunda: " + e.getMessage());
            return false;
        }
    }
}
