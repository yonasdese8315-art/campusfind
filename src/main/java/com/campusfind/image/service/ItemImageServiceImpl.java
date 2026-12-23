package com.campusfind.image.service;

import com.campusfind.common.file.FileSignatureValidator;
import com.campusfind.common.exception.BadRequestException;
import com.campusfind.common.exception.ResourceNotFoundException;
import com.campusfind.common.exception.UnauthorizedActionException;
import com.campusfind.image.dto.ItemImageResponse;
import com.campusfind.image.entity.ItemImage;
import com.campusfind.image.repository.ItemImageRepository;
import com.campusfind.item.entity.ItemReport;
import com.campusfind.item.repository.ItemReportRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
public class ItemImageServiceImpl implements ItemImageService {
    private static final long MAX_IMAGE_BYTES = 5L * 1024L * 1024L;
    private static final List<String> ALLOWED_TYPES = List.of("image/jpeg", "image/png", "image/webp");

    private final ItemImageRepository imageRepository;
    private final ItemReportRepository itemReportRepository;
    private final Path uploadDir;

    public ItemImageServiceImpl(
            ItemImageRepository imageRepository,
            ItemReportRepository itemReportRepository,
            @Value("${app.upload.dir:uploads}") String baseUploadDir) {
        this.imageRepository = imageRepository;
        this.itemReportRepository = itemReportRepository;
        this.uploadDir = Path.of(baseUploadDir, "item-images").toAbsolutePath().normalize();
    }

    @Override
    @Transactional
    public ItemImageResponse uploadImage(Integer reportId, Integer actorUserId, boolean isPrivileged, MultipartFile file) {
        ItemReport report = itemReportRepository.findByIdWithDetails(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Item report not found"));
        if (!isPrivileged && !report.getUser().getUserId().equals(actorUserId)) {
            throw new UnauthorizedActionException("You are not authorized to upload images for this item report");
        }
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Image file is required");
        }
        if (file.getSize() > MAX_IMAGE_BYTES) {
            throw new BadRequestException("Item image must not exceed 5 MB");
        }

        String contentType = file.getContentType() == null ? "" : file.getContentType().trim().toLowerCase(Locale.ROOT);
        if (!ALLOWED_TYPES.contains(contentType)) {
            throw new BadRequestException("Only JPEG, PNG, and WEBP item images are allowed");
        }
        if (!FileSignatureValidator.matches(file, contentType)) {
            throw new BadRequestException("Image content does not match the declared file type");
        }

        String ext = switch (contentType) {
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> ".jpg";
        };
        String fileName = UUID.randomUUID() + ext;

        try {
            Files.createDirectories(uploadDir);
            Path destination = uploadDir.resolve(fileName).normalize();
            if (!destination.startsWith(uploadDir)) {
                throw new BadRequestException("Invalid image filename");
            }
            Files.copy(file.getInputStream(), destination, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            throw new IllegalStateException("Could not store uploaded item image", ex);
        }

        ItemImage image = new ItemImage();
        image.setReport(report);
        image.setImagePath(fileName);
        ItemImage saved = imageRepository.save(image);
        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ItemImageResponse> getImagesForReport(Integer reportId, Integer requesterUserId, boolean isPrivileged) {
        ItemReport report = itemReportRepository.findByIdWithDetails(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Item report not found"));
        if (!isPrivileged && !report.getUser().getUserId().equals(requesterUserId)) {
            throw new UnauthorizedActionException("You are not authorized to view images for this item report");
        }
        return imageRepository.findByReport_ReportIdOrderByUploadedAtAsc(reportId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ImageDownload loadItemImage(Integer reportId, Integer imageId,
                                       Integer requesterUserId, boolean isPrivileged) {
        ItemReport report = itemReportRepository.findByIdWithDetails(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Item report not found"));
        if (!isPrivileged && !report.getUser().getUserId().equals(requesterUserId)) {
            throw new UnauthorizedActionException("You are not authorized to view images for this item report");
        }
        ItemImage image = imageRepository.findByImageIdAndReport_ReportId(imageId, reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Image not found"));
        return loadStoredImage(image.getImagePath());
    }

    private ImageDownload loadStoredImage(String fileName) {
        if (fileName == null || fileName.isBlank() || fileName.contains("..")
                || fileName.contains("/") || fileName.contains("\\")) {
            throw new ResourceNotFoundException("Image not found");
        }
        Path file = uploadDir.resolve(fileName).normalize();
        if (!file.startsWith(uploadDir) || !Files.isRegularFile(file)) {
            throw new ResourceNotFoundException("Image not found");
        }
        String lower = fileName.toLowerCase(Locale.ROOT);
        String contentType = lower.endsWith(".png") ? "image/png"
                : lower.endsWith(".webp") ? "image/webp"
                : "image/jpeg";
        return new ImageDownload(new FileSystemResource(file), contentType);
    }

    private ItemImageResponse toResponse(ItemImage image) {
        return new ItemImageResponse(
                image.getImageId(),
                image.getReport().getReportId(),
                toPrivateUrl(image.getReport().getReportId(), image.getImageId()),
                image.getUploadedAt()
        );
    }

    public static String toPrivateUrl(Integer reportId, Integer imageId) {
        if (reportId == null || imageId == null) {
            return null;
        }
        return "/api/items/" + reportId + "/images/" + imageId + "/content";
    }
}
