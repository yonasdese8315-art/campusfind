package com.campusfind.image.service;

import com.campusfind.common.exception.ResourceNotFoundException;
import com.campusfind.common.exception.UnauthorizedActionException;
import com.campusfind.image.entity.ItemImage;
import com.campusfind.image.repository.ItemImageRepository;
import com.campusfind.item.entity.ItemReport;
import com.campusfind.item.entity.ItemStatus;
import com.campusfind.item.entity.ReportReviewStatus;
import com.campusfind.item.repository.ItemReportRepository;
import com.campusfind.user.entity.User;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ItemImageServiceImplTest {
    @Mock ItemImageRepository imageRepository;
    @Mock ItemReportRepository itemReportRepository;
    @TempDir Path storageDirectory;

    @Test
    void reportImagesAreVisibleToOwnerAndPrivilegedStaffOnly() {
        ItemReport report = report(10, 4, ItemStatus.FOUND, ReportReviewStatus.APPROVED);
        when(itemReportRepository.findByIdWithDetails(10)).thenReturn(Optional.of(report));
        when(imageRepository.findByReport_ReportIdOrderByUploadedAtAsc(10)).thenReturn(List.of());
        ItemImageServiceImpl service = service();

        assertEquals(0, service.getImagesForReport(10, 4, false).size());
        assertEquals(0, service.getImagesForReport(10, 8, true).size());
        assertThrows(UnauthorizedActionException.class, () -> service.getImagesForReport(10, 8, false));
        verify(imageRepository, org.mockito.Mockito.times(2)).findByReport_ReportIdOrderByUploadedAtAsc(10);
    }

    @Test
    void imageMetadataContainsOnlyTheProtectedContentURL() {
        ItemReport report = report(10, 4, ItemStatus.FOUND, ReportReviewStatus.PENDING_REVIEW);
        ItemImage image = image("private.png", report);
        image.setImageId(21);
        when(itemReportRepository.findByIdWithDetails(10)).thenReturn(Optional.of(report));
        when(imageRepository.findByReport_ReportIdOrderByUploadedAtAsc(10)).thenReturn(List.of(image));

        assertEquals("/api/items/10/images/21/content",
                service().getImagesForReport(10, 4, false).getFirst().imageUrl());
    }

    @Test
    void ownerCanViewPendingReportImageButItRemainsPrivateFromOthers() throws Exception {
        ItemReport report = report(10, 4, ItemStatus.FOUND, ReportReviewStatus.PENDING_REVIEW);
        ItemImage image = image("pending.png", report);
        image.setImageId(21);
        Path imageDirectory = storageDirectory.resolve("item-images");
        Files.createDirectories(imageDirectory);
        Files.write(imageDirectory.resolve("pending.png"), new byte[]{1, 2, 3});
        when(itemReportRepository.findByIdWithDetails(10)).thenReturn(Optional.of(report));
        when(imageRepository.findByImageIdAndReport_ReportId(21, 10)).thenReturn(Optional.of(image));
        ItemImageServiceImpl service = service();

        ItemImageService.ImageDownload download = service.loadItemImage(10, 21, 4, false);
        assertEquals("image/png", download.contentType());
        assertEquals(true, download.resource().exists());
        assertEquals("/api/items/10/images/21/content", ItemImageServiceImpl.toPrivateUrl(10, 21));
    }

    @Test
    void privilegedStaffCanDownloadPrivateImageForAnyReport() throws Exception {
        ItemReport report = report(10, 4, ItemStatus.FOUND, ReportReviewStatus.PENDING_REVIEW);
        ItemImage image = image("pending.png", report);
        image.setImageId(21);
        Path imageDirectory = storageDirectory.resolve("item-images");
        Files.createDirectories(imageDirectory);
        Files.write(imageDirectory.resolve("pending.png"), new byte[]{1, 2, 3});
        when(itemReportRepository.findByIdWithDetails(10)).thenReturn(Optional.of(report));
        when(imageRepository.findByImageIdAndReport_ReportId(21, 10)).thenReturn(Optional.of(image));

        assertEquals("image/png", service().loadItemImage(10, 21, 8, true).contentType());
    }

    @Test
    void nonOwnerCannotDownloadReportImage() {
        when(itemReportRepository.findByIdWithDetails(10))
                .thenReturn(Optional.of(report(10, 4, ItemStatus.FOUND, ReportReviewStatus.PENDING_REVIEW)));

        assertThrows(UnauthorizedActionException.class,
                () -> service().loadItemImage(10, 21, 8, false));
        verify(imageRepository, never()).findByImageIdAndReport_ReportId(21, 10);
    }

    @Test
    void imageBytesRequireAnImageRecordBelongingToTheReport() {
        when(itemReportRepository.findByIdWithDetails(10))
                .thenReturn(Optional.of(report(10, 4, ItemStatus.FOUND, ReportReviewStatus.PENDING_REVIEW)));
        when(imageRepository.findByImageIdAndReport_ReportId(21, 10)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> service().loadItemImage(10, 21, 4, false));
    }

    private ItemImageServiceImpl service() {
        return new ItemImageServiceImpl(imageRepository, itemReportRepository, storageDirectory.toString());
    }

    private ItemImage image(String fileName, ItemReport report) {
        ItemImage image = new ItemImage();
        image.setImagePath(fileName);
        image.setReport(report);
        return image;
    }

    private ItemReport report(Integer reportId, Integer ownerId, ItemStatus status, ReportReviewStatus reviewStatus) {
        ItemReport report = new ItemReport();
        report.setReportId(reportId);
        report.setUser(user(ownerId));
        report.setStatus(status);
        report.setReviewStatus(reviewStatus);
        return report;
    }

    private User user(Integer id) {
        User user = new User();
        user.setUserId(id);
        return user;
    }
}
