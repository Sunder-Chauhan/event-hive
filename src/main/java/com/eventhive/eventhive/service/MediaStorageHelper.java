package com.eventhive.eventhive.service;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Component
public class MediaStorageHelper {

    public static final long MAX_FILE_SIZE_BYTES = 50L * 1024 * 1024;

    public static final Set<String> PHOTO_EXTENSIONS = Set.of(".jpg", ".jpeg", ".png", ".gif", ".webp");
    public static final Set<String> GALLERY_EXTENSIONS = Set.of(
            ".jpg", ".jpeg", ".png", ".gif", ".webp",
            ".mp4", ".webm", ".ogg", ".mov"
    );

    private static final Map<String, MediaSpec> ALLOWED_MEDIA = Map.of(
            ".jpg", new MediaSpec("PHOTO", "image/jpeg"),
            ".jpeg", new MediaSpec("PHOTO", "image/jpeg"),
            ".png", new MediaSpec("PHOTO", "image/png"),
            ".gif", new MediaSpec("PHOTO", "image/gif"),
            ".webp", new MediaSpec("PHOTO", "image/webp"),
            ".mp4", new MediaSpec("VIDEO", "video/mp4"),
            ".webm", new MediaSpec("VIDEO", "video/webm"),
            ".ogg", new MediaSpec("VIDEO", "video/ogg"),
            ".mov", new MediaSpec("VIDEO", "video/quicktime")
    );

    /** Ensure upload directory exists and return its normalized absolute path. */
    public Path initDirectory(String uploadDir) {
        Path root = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
            return root;
        } catch (IOException e) {
            throw new IllegalStateException("Unable to initialize upload directory: " + uploadDir, e);
        }
    }

    /** Validate file size, extension allowlist, and magic bytes, then save with a safe UUID filename. */
    public StoredFileResult storeValidatedFile(MultipartFile file,
                                               Path rootDir,
                                               Set<String> allowedExtensions,
                                               String unsupportedMessage) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please choose a file to upload.");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new IllegalArgumentException("File exceeds the 50 MB upload limit.");
        }

        String originalName = sanitizeOriginalFilename(file.getOriginalFilename());
        String extension = extractLowerExtension(originalName);
        if (!allowedExtensions.contains(extension)) {
            throw new IllegalArgumentException(unsupportedMessage);
        }

        MediaSpec spec = ALLOWED_MEDIA.get(extension);
        if (spec == null) {
            throw new IllegalArgumentException(unsupportedMessage);
        }

        validateFileSignature(file, extension);

        String storedFileName = UUID.randomUUID() + extension;
        Path targetPath = resolveSafePath(rootDir, storedFileName);
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, targetPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            deleteQuietly(rootDir, storedFileName);
            throw new IllegalStateException("Failed to save uploaded media file.", e);
        }

        return new StoredFileResult(
                storedFileName,
                originalName,
                spec.mediaType(),
                spec.contentType(),
                file.getSize()
        );
    }

    /** Load an existing file safely from rootDir for inline response streaming. */
    public Resource loadSafeResource(Path rootDir, String storedFileName) {
        Path filePath = resolveSafePath(rootDir, storedFileName);
        if (!Files.exists(filePath) || !Files.isRegularFile(filePath)) {
            throw new IllegalArgumentException("Uploaded media file could not be found on disk.");
        }
        return new FileSystemResource(filePath);
    }

    public MediaType parseContentType(String contentType) {
        return MediaType.parseMediaType(contentType);
    }

    /** Delete a previously stored file inside rootDir without failing if already absent. */
    public void deleteQuietly(Path rootDir, String storedFileName) {
        if (storedFileName == null || storedFileName.trim().isEmpty()) {
            return;
        }
        try {
            Files.deleteIfExists(resolveSafePath(rootDir, storedFileName));
        } catch (IOException | RuntimeException ignored) {
            // Keep deletion resilient if file was already removed externally
        }
    }

    public Path resolveSafePath(Path rootDir, String storedFileName) {
        if (storedFileName == null || storedFileName.trim().isEmpty()) {
            throw new IllegalArgumentException("Invalid stored filename.");
        }
        Path resolved = rootDir.resolve(storedFileName).normalize();
        if (!resolved.startsWith(rootDir)) {
            throw new SecurityException("Invalid media storage path.");
        }
        return resolved;
    }

    private void validateFileSignature(MultipartFile file, String extension) {
        byte[] header = new byte[16];
        int bytesRead;
        try (InputStream in = file.getInputStream()) {
            bytesRead = in.read(header);
        } catch (IOException e) {
            throw new IllegalArgumentException("Unable to inspect uploaded file.", e);
        }

        if (bytesRead < 4 || !matchesMagicBytes(header, bytesRead, extension)) {
            throw new IllegalArgumentException("Uploaded file contents do not match the selected media format.");
        }
    }

    private boolean matchesMagicBytes(byte[] h, int len, String ext) {
        return switch (ext) {
            case ".jpg", ".jpeg" -> (h[0] & 0xFF) == 0xFF && (h[1] & 0xFF) == 0xD8 && (h[2] & 0xFF) == 0xFF;
            case ".png" -> len >= 8
                    && (h[0] & 0xFF) == 0x89 && h[1] == 0x50 && h[2] == 0x4E && h[3] == 0x47
                    && (h[4] & 0xFF) == 0x0D && (h[5] & 0xFF) == 0x0A && (h[6] & 0xFF) == 0x1A && (h[7] & 0xFF) == 0x0A;
            case ".gif" -> len >= 6 && asciiEquals(h, 0, "GIF8");
            case ".webp" -> len >= 12 && asciiEquals(h, 0, "RIFF") && asciiEquals(h, 8, "WEBP");
            case ".webm" -> (h[0] & 0xFF) == 0x1A && (h[1] & 0xFF) == 0x45
                    && (h[2] & 0xFF) == 0xDF && (h[3] & 0xFF) == 0xA3;
            case ".ogg" -> asciiEquals(h, 0, "OggS");
            case ".mp4" -> len >= 8 && asciiEquals(h, 4, "ftyp");
            case ".mov" -> len >= 8 && (asciiEquals(h, 4, "ftyp")
                    || asciiEquals(h, 4, "moov")
                    || asciiEquals(h, 4, "mdat")
                    || asciiEquals(h, 4, "wide")
                    || asciiEquals(h, 4, "free")
                    || asciiEquals(h, 4, "skip"));
            default -> false;
        };
    }

    private boolean asciiEquals(byte[] buf, int offset, String expected) {
        byte[] target = expected.getBytes(StandardCharsets.US_ASCII);
        if (buf.length < offset + target.length) {
            return false;
        }
        for (int i = 0; i < target.length; i++) {
            if (buf[offset + i] != target[i]) {
                return false;
            }
        }
        return true;
    }

    private String sanitizeOriginalFilename(String rawName) {
        if (rawName == null || rawName.trim().isEmpty()) {
            return "media";
        }
        String justName = Paths.get(rawName).getFileName().toString().trim();
        return justName.length() > 180 ? justName.substring(justName.length() - 180) : justName;
    }

    private String extractLowerExtension(String fileName) {
        int dot = fileName.lastIndexOf('.');
        if (dot < 0 || dot == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(dot).toLowerCase(Locale.ROOT);
    }

    private record MediaSpec(String mediaType, String contentType) {
    }

    public record StoredFileResult(
            String storedFileName,
            String originalFileName,
            String mediaType,
            String contentType,
            long fileSize
    ) {
    }
}
