package com.campusfind.image.service;

import com.campusfind.image.dto.ItemImageResponse;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface ItemImageService {
    ItemImageResponse uploadImage(Integer reportId, Integer actorUserId, boolean isPrivileged, MultipartFile file);

    List<ItemImageResponse> getImagesForReport(Integer reportId, Integer requesterUserId, boolean isPrivileged);

    ImageDownload loadItemImage(Integer reportId, Integer imageId, Integer requesterUserId, boolean isPrivileged);

    record ImageDownload(Resource resource, String contentType) {
    }
}
