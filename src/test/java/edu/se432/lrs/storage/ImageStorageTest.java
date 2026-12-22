package edu.se432.lrs.storage;

import edu.se432.lrs.exception.ValidationException;
import jakarta.servlet.http.Part;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class ImageStorageTest {

    private static final byte[] PNG_HEAD = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
    private static final byte[] JPEG_HEAD = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0};

    @TempDir
    Path dir;

    private static Part part(byte[] data) throws IOException {
        Part p = mock(Part.class);
        when(p.getSize()).thenReturn((long) data.length);
        when(p.getInputStream()).thenAnswer(i -> new ByteArrayInputStream(data));
        when(p.getSubmittedFileName()).thenReturn("photo.png");
        return p;
    }

    private static byte[] withHead(byte[] head, int size) {
        byte[] data = Arrays.copyOf(head, size);
        Arrays.fill(data, head.length, size, (byte) 7);
        return data;
    }

    private static String imageError(Runnable r) {
        ValidationException e = assertThrows(ValidationException.class, r::run);
        assertEquals(1, e.getFieldErrors().size());
        return e.getFieldErrors().get("image");
    }

    @Test
    void validPngIsStoredWithUuidName() throws IOException {
        ImageStorage storage = new ImageStorage(dir);
        byte[] data = withHead(PNG_HEAD, 1000);

        String name = storage.store(part(data));

        assertTrue(name.matches("[0-9a-f-]{36}\\.png"), name);
        assertArrayEquals(data, Files.readAllBytes(storage.resolve(name)));
    }

    @Test
    void validJpegIsStoredWithUuidName() throws IOException {
        ImageStorage storage = new ImageStorage(dir);

        String name = storage.store(part(withHead(JPEG_HEAD, 2000)));

        assertTrue(name.matches("[0-9a-f-]{36}\\.jpg"), name);
        assertTrue(Files.isRegularFile(dir.resolve(name)));
    }

    @Test
    void exactlyFiveMegabytesIsAccepted() throws IOException {
        ImageStorage storage = new ImageStorage(dir);
        String name = storage.store(part(withHead(PNG_HEAD, (int) ImageStorage.MAX_BYTES)));
        assertEquals(ImageStorage.MAX_BYTES, Files.size(storage.resolve(name)));
    }

    @Test
    void fiveMegabytesPlusOneByteIsRejected() throws IOException {
        ImageStorage storage = new ImageStorage(dir);
        Part p = part(withHead(PNG_HEAD, (int) ImageStorage.MAX_BYTES + 1));

        assertEquals("Image must be 5 MB or smaller.", imageError(() -> storage.store(p)));
        assertNoFilesLeft();
    }

    @Test
    void streamLongerThanDeclaredSizeIsRejected() throws IOException {
        ImageStorage storage = new ImageStorage(dir);
        byte[] data = withHead(PNG_HEAD, (int) ImageStorage.MAX_BYTES + 10);
        Part p = mock(Part.class);
        when(p.getSize()).thenReturn(100L);                       // the client lies about the size
        when(p.getInputStream()).thenAnswer(i -> new ByteArrayInputStream(data));

        assertEquals("Image must be 5 MB or smaller.", imageError(() -> storage.store(p)));
        assertNoFilesLeft();
    }

    @Test
    void textFileRenamedToPngIsRejected() throws IOException {
        ImageStorage storage = new ImageStorage(dir);
        Part p = part("hello, I am not an image".getBytes(StandardCharsets.UTF_8));

        assertEquals("Image must be a JPEG or PNG file.", imageError(() -> storage.store(p)));
        assertNoFilesLeft();
    }

    @Test
    void emptyPartIsRejected() throws IOException {
        ImageStorage storage = new ImageStorage(dir);
        Part p = part(new byte[0]);

        assertEquals("Choose an image file.", imageError(() -> storage.store(p)));
        assertEquals("Choose an image file.", imageError(() -> storage.store(null)));
    }

    @Test
    void resolveRefusesNamesItDidNotProduce() {
        ImageStorage storage = new ImageStorage(dir);
        assertThrows(IllegalArgumentException.class, () -> storage.resolve("../../etc/passwd"));
        assertThrows(IllegalArgumentException.class, () -> storage.resolve("photo.png"));
    }

    @Test
    void deleteRemovesTheFileAndIsSilentWhenMissing() throws IOException {
        ImageStorage storage = new ImageStorage(dir);
        String name = storage.store(part(withHead(PNG_HEAD, 100)));

        storage.delete(name);
        storage.delete(name);
        storage.delete(null);

        assertFalse(Files.exists(dir.resolve(name)));
    }

    private void assertNoFilesLeft() throws IOException {
        try (var files = Files.list(dir)) {
            assertEquals(0, files.count(), "no stored or temporary file may remain");
        }
    }
}
