package edu.se432.lrs.storage;

import edu.se432.lrs.exception.DataAccessException;
import edu.se432.lrs.exception.ValidationException;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Stores uploaded resource images on disk, OUTSIDE the web application (LRS_UPLOAD_DIR), so an
 * uploaded file can never be executed or served directly by Tomcat.
 *
 * <p>An image is accepted only if it is at most 5 MB and its first bytes ("magic bytes") are those
 * of a JPEG or a PNG. The file name and Content-Type sent by the browser are ignored, because the
 * user controls them. The stored name is a random UUID, so names cannot clash or be guessed.
 */
public final class ImageStorage {

    public static final long MAX_BYTES = 5L * 1024 * 1024;
    public static final String TOO_LARGE = "Image must be 5 MB or smaller.";

    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] PNG = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
    /** Only names this class produced are ever resolved: blocks "../" path tricks. */
    private static final Pattern STORED_NAME = Pattern.compile("[0-9a-f\\-]{36}\\.(jpg|png)");

    private final Path uploadDir;

    public ImageStorage(Path uploadDir) {
        this.uploadDir = uploadDir.toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.uploadDir);
        } catch (IOException e) {
            throw new DataAccessException("Cannot create upload folder " + this.uploadDir, e);
        }
    }

    /** Validates and saves the image. Returns the stored name {@code <uuid>.jpg} or {@code <uuid>.png}. */
    public String store(Part part) {
        if (part == null || part.getSize() <= 0) {
            throw new ValidationException("image", "Choose an image file.");
        }
        if (part.getSize() > MAX_BYTES) {
            throw new ValidationException("image", TOO_LARGE);
        }
        Path tmp = null;
        try (InputStream in = part.getInputStream()) {
            byte[] head = in.readNBytes(PNG.length);
            String ext = startsWith(head, PNG) ? "png" : startsWith(head, JPEG) ? "jpg" : null;
            if (ext == null) {
                throw new ValidationException("image", "Image must be a JPEG or PNG file.");
            }
            tmp = Files.createTempFile(uploadDir, "upload-", ".tmp");
            long written = head.length;
            try (OutputStream out = Files.newOutputStream(tmp)) {
                out.write(head);
                byte[] buf = new byte[8192];
                int n;
                while ((n = in.read(buf)) != -1) {
                    written += n;
                    if (written > MAX_BYTES) {           // never trust the declared size alone
                        throw new ValidationException("image", TOO_LARGE);
                    }
                    out.write(buf, 0, n);
                }
            }
            String name = UUID.randomUUID() + "." + ext;
            Files.move(tmp, uploadDir.resolve(name), StandardCopyOption.ATOMIC_MOVE);
            tmp = null;
            return name;
        } catch (IOException e) {
            throw new DataAccessException("Could not save the image.", e);
        } finally {
            deleteQuietly(tmp);
        }
    }

    /** Path of a stored image. Throws IllegalArgumentException for a name this class did not produce. */
    public Path resolve(String storedName) {
        if (storedName == null || !STORED_NAME.matcher(storedName).matches()) {
            throw new IllegalArgumentException("Not a stored image name: " + storedName);
        }
        return uploadDir.resolve(storedName);
    }

    /** Deletes a stored image; silent if it is missing or the name is null. */
    public void delete(String storedName) {
        if (storedName == null || !STORED_NAME.matcher(storedName).matches()) {
            return;
        }
        deleteQuietly(uploadDir.resolve(storedName));
    }

    /** "image/png" or "image/jpeg" from the stored name. */
    public static String contentType(String storedName) {
        return storedName != null && storedName.endsWith(".png") ? "image/png" : "image/jpeg";
    }

    private static boolean startsWith(byte[] data, byte[] prefix) {
        return data.length >= prefix.length && Arrays.equals(data, 0, prefix.length, prefix, 0, prefix.length);
    }

    private static void deleteQuietly(Path p) {
        if (p == null) {
            return;
        }
        try {
            Files.deleteIfExists(p);
        } catch (IOException ignored) {
            // nothing useful to do: a leftover file does no harm
        }
    }
}
