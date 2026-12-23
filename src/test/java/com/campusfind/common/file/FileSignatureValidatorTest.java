package com.campusfind.common.file;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FileSignatureValidatorTest {
    @Test
    void acceptsPngBytesDeclaredAsPng() {
        byte[] pngHeader = {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A};
        MockMultipartFile file = new MockMultipartFile("file", "photo.png", "image/png", pngHeader);

        assertTrue(FileSignatureValidator.matches(file, "image/png"));
    }

    @Test
    void rejectsExecutableBytesDeclaredAsPng() {
        MockMultipartFile file = new MockMultipartFile("file", "photo.png", "image/png", new byte[]{'M', 'Z', 0, 0, 0, 0});

        assertFalse(FileSignatureValidator.matches(file, "image/png"));
    }

    @Test
    void rejectsUnsupportedContentTypes() {
        MockMultipartFile file = new MockMultipartFile("file", "data.txt", "text/plain", "hello".getBytes());

        assertFalse(FileSignatureValidator.matches(file, "text/plain"));
    }
}
