package com.example.library.service.catalog;

import com.example.library.dto.form.catalog.*;
import com.example.library.model.catalog.*;
import com.example.library.repository.catalog.*;
import com.example.library.repository.circulation.*;
import com.example.library.model.circulation.*;
import com.example.library.common.AppException;
import com.example.library.config.BookCoverStorageProperties;
import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class BookCoverStorageService {

    private static final List<String> ALLOWED_EXTENSIONS = List.of("jpg", "jpeg", "png", "webp", "gif");

    private final BookCoverStorageProperties properties;

    public BookCoverStorageService(BookCoverStorageProperties properties) {
        this.properties = properties;
    }

    @PostConstruct
    void ensureDirectoryExists() {
        try {
            Files.createDirectories(coversDirectory());
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to initialize book cover storage.", ex);
        }
    }

    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        if (file.getSize() > properties.maxFileSizeBytes()) {
            throw new AppException("Cover image is too large. Please upload an image up to 5 MB.");
        }

        String extension = resolveExtension(file);
        String filename = "cover-" + UUID.randomUUID() + "." + extension;
        Path destination = coversDirectory().resolve(filename).normalize();

        try (InputStream inputStream = file.getInputStream()) {
            Files.copy(inputStream, destination, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new AppException("Failed to save the uploaded cover image.");
        }

        return "/uploads/book-covers/" + filename;
    }

    public void deleteIfManaged(String coverUrl) {
        if (coverUrl == null || !coverUrl.startsWith("/uploads/book-covers/")) {
            return;
        }

        String filename = coverUrl.substring("/uploads/book-covers/".length());
        Path file = coversDirectory().resolve(filename).normalize();
        if (!file.startsWith(coversDirectory())) {
            return;
        }

        try {
            Files.deleteIfExists(file);
        } catch (IOException ignored) {
            // Best-effort cleanup only.
        }
    }

    private Path coversDirectory() {
        return Paths.get(properties.baseDir()).toAbsolutePath().normalize().resolve("book-covers");
    }

    private String resolveExtension(MultipartFile file) {
        String originalFilename = file.getOriginalFilename();
        if (originalFilename != null && originalFilename.contains(".")) {
            String extension = originalFilename.substring(originalFilename.lastIndexOf('.') + 1).toLowerCase(Locale.ROOT);
            if (ALLOWED_EXTENSIONS.contains(extension)) {
                return extension;
            }
        }

        String contentType = file.getContentType();
        if (contentType != null) {
            return switch (contentType.toLowerCase(Locale.ROOT)) {
                case "image/jpeg", "image/jpg" -> "jpg";
                case "image/png" -> "png";
                case "image/webp" -> "webp";
                case "image/gif" -> "gif";
                default -> throw new AppException("Unsupported image format. Use JPG, PNG, WEBP, or GIF.");
            };
        }

        throw new AppException("Unsupported image format. Use JPG, PNG, WEBP, or GIF.");
    }
}
