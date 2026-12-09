package util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.UUID;
import javax.servlet.http.Part;

/**
 * Lưu trữ ảnh upload runtime an toàn ngoài thư mục WAR (Hybrid 2 lớp - Mục 8.4).
 */
public final class FileUploadUtil {

    private static final Set<String> ALLOWED_EXTENSIONS = new HashSet<>(
            Arrays.asList(".jpg", ".jpeg", ".png", ".webp")
    );
    private static final long DEFAULT_MAX_SIZE = 5L * 1024L * 1024L; // 5MB

    private static final Path BASE_UPLOAD_DIR;
    private static final long MAX_FILE_SIZE;

    static {
        Properties props = new Properties();
        try (InputStream in = FileUploadUtil.class.getClassLoader().getResourceAsStream("app.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (IOException ignored) {
            // Use defaults
        }

        String configuredDir = props.getProperty("upload.base.dir", "").trim();
        if (configuredDir.isEmpty()) {
            BASE_UPLOAD_DIR = Paths.get(System.getProperty("user.home"), "restaurant_web_uploads")
                    .toAbsolutePath().normalize();
        } else {
            BASE_UPLOAD_DIR = Paths.get(configuredDir).toAbsolutePath().normalize();
        }

        long maxSize = DEFAULT_MAX_SIZE;
        String configuredMax = props.getProperty("upload.max.size.bytes", "").trim();
        if (!configuredMax.isEmpty()) {
            try {
                maxSize = Long.parseLong(configuredMax);
            } catch (NumberFormatException ignored) {
                maxSize = DEFAULT_MAX_SIZE;
            }
        }
        MAX_FILE_SIZE = maxSize;
    }

    private FileUploadUtil() {
    }

    public static Path getBaseUploadDir() {
        return BASE_UPLOAD_DIR;
    }

    /**
     * Lưu Part upload vào thư mục con (ví dụ "menu" hoặc "qr") và trả về đường dẫn tương đối "/uploads/<subFolder>/<uuid>.<ext>".
     */
    public static String saveImage(Part filePart, String subFolder) throws IOException {
        if (filePart == null || filePart.getSize() <= 0) {
            return null;
        }
        if (filePart.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("Kích thước ảnh vượt quá giới hạn cho phép (tối đa 5MB).");
        }

        String submittedName = filePart.getSubmittedFileName();
        String ext = extractValidExtension(submittedName);
        if (ext == null) {
            throw new IllegalArgumentException("Định dạng ảnh không hợp lệ. Chỉ chấp nhận .jpg, .jpeg, .png, .webp.");
        }

        String safeFolder = sanitizeSubFolder(subFolder);
        Path targetDir = BASE_UPLOAD_DIR.resolve(safeFolder).normalize();
        if (!targetDir.startsWith(BASE_UPLOAD_DIR)) {
            throw new SecurityException("Thư mục lưu ảnh không hợp lệ.");
        }
        Files.createDirectories(targetDir);

        String fileName = UUID.randomUUID().toString() + ext;
        Path targetFile = targetDir.resolve(fileName).normalize();
        if (!targetFile.startsWith(targetDir)) {
            throw new SecurityException("Đường dẫn tệp không hợp lệ.");
        }

        try (InputStream input = filePart.getInputStream()) {
            Files.copy(input, targetFile, StandardCopyOption.REPLACE_EXISTING);
        }

        return "/uploads/" + safeFolder + "/" + fileName;
    }

    /**
     * Resolve đường dẫn từ request pathInfo (ví dụ "/menu/abc.png") an toàn, chống Path Traversal.
     */
    public static Path resolveSafePath(String relativePath) {
        if (relativePath == null || relativePath.trim().isEmpty() || relativePath.contains("..")) {
            return null;
        }
        String cleaned = relativePath.replace('\\', '/');
        while (cleaned.startsWith("/")) {
            cleaned = cleaned.substring(1);
        }
        if (cleaned.isEmpty()) {
            return null;
        }
        Path resolved = BASE_UPLOAD_DIR.resolve(cleaned).normalize();
        if (!resolved.startsWith(BASE_UPLOAD_DIR)) {
            return null;
        }
        return resolved;
    }

    private static String extractValidExtension(String fileName) {
        if (fileName == null) {
            return null;
        }
        int dotIndex = fileName.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == fileName.length() - 1) {
            return null;
        }
        String ext = fileName.substring(dotIndex).toLowerCase(Locale.ROOT);
        return ALLOWED_EXTENSIONS.contains(ext) ? ext : null;
    }

    private static String sanitizeSubFolder(String subFolder) {
        if (subFolder == null || subFolder.trim().isEmpty()) {
            return "general";
        }
        String cleaned = subFolder.trim().replaceAll("[^a-zA-Z0-9_-]", "");
        return cleaned.isEmpty() ? "general" : cleaned;
    }
}
