package com.campusfind.item;

import com.campusfind.item.dto.ItemResponse;
import com.campusfind.item.dto.PublicItemResponse;
import com.campusfind.item.entity.CustodyStatus;
import com.campusfind.item.entity.ItemStatus;
import com.campusfind.item.entity.ReportReviewStatus;
import com.campusfind.item.entity.ReportType;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class PublicItemResponsePrivacyTest {
    @Test
    void publicItemResponsesDoNotExposePrivateVerificationDetailsOrImages() {
        ItemResponse internal = new ItemResponse(
                10, "Laptop", "A laptop was found", ReportType.FOUND, ItemStatus.IN_OFFICE,
                LocalDate.now(), 1, "Electronics", null, null, null, null, null, null, null,
                "/api/items/10/images/21/content", 0, false, 4, "Finder",
                LocalDateTime.now(), null, UUID.randomUUID(), ReportReviewStatus.APPROVED,
                CustodyStatus.RECEIVED_IN_OFFICE, null, null, null, "Blue mark on the battery cover"
        );

        PublicItemResponse publicResponse = PublicItemResponse.from(internal);

        assertEquals(internal.publicId(), publicResponse.publicId());
        assertFalse(Arrays.stream(PublicItemResponse.class.getRecordComponents())
                .anyMatch(component -> component.getName().equals("verificationDetails")));
        assertFalse(Arrays.stream(PublicItemResponse.class.getRecordComponents())
                .anyMatch(component -> component.getName().equals("imageUrl")));
    }
}
