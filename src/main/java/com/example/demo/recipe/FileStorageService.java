package com.example.demo.recipe;

import com.example.demo.admin.AdminRepository;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.MemoryCacheImageInputStream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;

import static java.nio.file.LinkOption.NOFOLLOW_LINKS;
import static java.nio.file.StandardOpenOption.CREATE;
import static java.nio.file.StandardOpenOption.WRITE;

@Service
public class FileStorageService {
    private static final Logger log = LoggerFactory.getLogger(FileStorageService.class);
    private static final String AWAL_PATH = "uploads/";
    private final AdminRepository adminRepository;
    private final Path folderFoto;
    private final Path folderPenanda;
    private final DataSize batasFoto;

    public FileStorageService(AdminRepository adminRepository, @Value("${app.upload-dir:uploads}") String lokasi,
                              @Value("${spring.servlet.multipart.max-file-size:5MB}") String batasFoto) {
        this.adminRepository = adminRepository;
        this.folderFoto = Path.of(lokasi).toAbsolutePath().normalize();
        this.folderPenanda = folderFoto.resolveSibling("." + folderFoto.getFileName() + "-hapus");
        this.batasFoto = DataSize.parse(batasFoto);
    }

    public Path lokasiUpload() {
        return folderFoto;
    }

    public long batasFotoDalamByte() {
        return batasFoto.toBytes();
    }

    private String ekstensiFoto(MultipartFile photo) {
        if (photo.getSize() > batasFotoDalamByte()) {
            throw new IllegalArgumentException("Ukuran foto melebihi batas upload.");
        }
        String contentType = photo.getContentType();
        String format;
        if ("image/jpeg".equals(contentType)) {
            format = "jpeg";
        } else if ("image/png".equals(contentType)) {
            format = "png";
        } else {
            throw new IllegalArgumentException("Format foto harus JPG atau PNG.");
        }

        try (InputStream input = photo.getInputStream(); var image = new MemoryCacheImageInputStream(input)) {
            var readers = ImageIO.getImageReaders(image);
            if (readers.hasNext()) {
                ImageReader reader = readers.next();
                try {
                    reader.setInput(image, true, true);
                    if (reader.getFormatName().equalsIgnoreCase(format)
                            && reader.getWidth(0) > 0 && reader.getHeight(0) > 0) {
                        return "jpeg".equals(format) ? ".jpg" : ".png";
                    }
                } finally {
                    reader.dispose();
                }
            }
        } catch (IOException e) {
            throw new IllegalArgumentException("Foto tidak bisa dibaca.", e);
        }
        throw new IllegalArgumentException("Isi foto bukan gambar JPG atau PNG yang valid.");
    }

    public String simpanFoto(MultipartFile photo) throws IOException {
        String ekstensi = ekstensiFoto(photo);

        //3 siapkan folder fisik 'uploads' jika belum ada
        periksaFolder();
        Files.createDirectories(folderFoto);

        //4 buat nama file unik & simpan file fisik
        Path filePath = Files.createTempFile(folderFoto, "resep-", ekstensi);

        //5 format photo_path wajib 'uploads/nama-file'
        String photoPath = AWAL_PATH + filePath.getFileName();

        try (InputStream input = photo.getInputStream()) {
            Files.copy(input, filePath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            bersihkanFotoBaru(photoPath);
            throw e;
        }
        return photoPath;
    }

    public void tandaiFoto(String photoPath) throws IOException {
        if (photoPath == null || photoPath.isBlank()) {
            return;
        }

        String[] bagian = photoPath.split("/", -1);
        if (bagian.length != 2 || !photoPath.startsWith(AWAL_PATH)) {
            throw new IOException("Path foto harus berupa uploads/nama-file.");
        }
        String nama = bagian[1];
        if (nama.isBlank() || nama.equals(".") || nama.equals("..") || nama.contains("\\") || nama.contains(":")) {
            throw new IOException("Nama foto tidak valid.");
        }

        periksaFolder();
        Path foto = folderFoto.resolve(nama);
        if (Files.notExists(foto, NOFOLLOW_LINKS)) {
            return;
        }
        if (!Files.isRegularFile(foto, NOFOLLOW_LINKS)) {
            throw new IOException("Path foto harus mengarah ke file biasa.");
        }
        Files.createDirectories(folderPenanda);
        Files.writeString(folderPenanda.resolve(nama), "", CREATE, WRITE, NOFOLLOW_LINKS);
    }

    public boolean bersihkanFoto() {
        return adminRepository.bersihkanFoto();
    }

    public void bersihkanFotoBaru(String photoPath) {
        if (photoPath == null) {
            return;
        }
        try {
            tandaiFoto(photoPath);
            bersihkanFoto();
        } catch (IOException e) {
            log.warn("Foto dari penyimpanan yang gagal belum bisa dibersihkan.", e);
        }
    }

    private void periksaFolder() throws IOException {
        if (Files.isSymbolicLink(folderFoto) || Files.isSymbolicLink(folderPenanda)) {
            throw new IOException("Periksa lokasi folder foto.");
        }
    }
}
