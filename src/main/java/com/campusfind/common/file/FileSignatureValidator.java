package com.campusfind.common.file;

import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

/** Validates uploaded media using its file signature instead of trusting the multipart header alone. */
public final class FileSignatureValidator {
    private FileSignatureValidator() {
    }

    public static boolean matches(MultipartFile file, String contentType) {
        if (file == null || file.isEmpty() || contentType == null) {
            return false;
        }
        try (InputStream input = file.getInputStream()) {
            byte[] header = input.readNBytes(12);
            return switch (contentType) {
                case "image/jpeg" -> header.length >= 3
                        && unsigned(header[0]) == 0xFF
                        && unsigned(header[1]) == 0xD8
                        && unsigned(header[2]) == 0xFF;
                case "image/png" -> startsWith(header, new byte[]{(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A});
                case "image/webp" -> header.length >= 12
                        && asciiAt(header, 0, "RIFF")
                        && asciiAt(header, 8, "WEBP");
                case "application/pdf" -> startsWith(header, "%PDF-".getBytes(StandardCharsets.US_ASCII));
                default -> false;
            };
        } catch (IOException ex) {
            throw new IllegalStateException("Could not inspect uploaded file content", ex);
        }
    }

    private static boolean startsWith(byte[] value, byte[] prefix) {
        if (value.length < prefix.length) return false;
        for (int index = 0; index < prefix.length; index++) {
            if (value[index] != prefix[index]) return false;
        }
        return true;
    }

    private static boolean asciiAt(byte[] value, int offset, String expected) {
        byte[] bytes = expected.getBytes(StandardCharsets.US_ASCII);
        if (value.length < offset + bytes.length) return false;
        for (int index = 0; index < bytes.length; index++) {
            if (value[offset + index] != bytes[index]) return false;
        }
        return true;
    }

    private static int unsigned(byte value) {
        return value & 0xFF;
    }
}
