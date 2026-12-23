package com.campusfind.image.controller;

import com.campusfind.common.response.ApiResponse;
import com.campusfind.image.dto.ItemImageResponse;
import com.campusfind.image.service.ItemImageService;
import com.campusfind.security.CustomUserDetails;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
public class ItemImageController {
    private final ItemImageService itemImageService;

    public ItemImageController(ItemImageService itemImageService) {
        this.itemImageService = itemImageService;
    }

    @PostMapping(value = "/api/items/{reportId}/images", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    @io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth")
    public ApiResponse<ItemImageResponse> uploadItemImage(
            @PathVariable Integer reportId,
            @AuthenticationPrincipal CustomUserDetails actor,
            @RequestPart("file") MultipartFile file) {
        boolean isPrivileged = actor != null && actor.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(role -> role.equals("ROLE_OFFICER") || role.equals("ROLE_ADMIN"));
        return ApiResponse.ok(
                "Item image uploaded",
                itemImageService.uploadImage(reportId, actor.getUserId(), isPrivileged, file)
        );
    }

    @GetMapping("/api/items/{reportId}/images")
    @io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth")
    public ApiResponse<List<ItemImageResponse>> getItemImages(
            @PathVariable Integer reportId,
            @AuthenticationPrincipal CustomUserDetails actor) {
        boolean isPrivileged = actor != null && actor.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(role -> role.equals("ROLE_OFFICER") || role.equals("ROLE_ADMIN"));
        return ApiResponse.ok("Item images retrieved",
                itemImageService.getImagesForReport(reportId, actor.getUserId(), isPrivileged));
    }

    @GetMapping("/api/items/{reportId}/images/{imageId}/content")
    @io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<Resource> downloadItemImage(
            @PathVariable Integer reportId,
            @PathVariable Integer imageId,
            @AuthenticationPrincipal CustomUserDetails actor) {
        boolean isPrivileged = actor != null && actor.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch(role -> role.equals("ROLE_OFFICER") || role.equals("ROLE_ADMIN"));
        ItemImageService.ImageDownload download = itemImageService.loadItemImage(
                reportId, imageId, actor.getUserId(), isPrivileged);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(download.contentType()))
                .header("Cache-Control", "no-store")
                .body(download.resource());
    }

}
