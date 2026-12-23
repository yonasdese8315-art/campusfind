package com.campusfind.image.dto;

import java.time.LocalDateTime;

public record ItemImageResponse(
        Integer imageId,
        Integer reportId,
        String imageUrl,
        LocalDateTime uploadedAt
) {
}
