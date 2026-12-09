package com.wolaitou.content.controller;

import com.wolaitou.common.api.ApiResponse;
import com.wolaitou.content.dto.BannerRequest;
import com.wolaitou.content.dto.BannerView;
import com.wolaitou.content.dto.HelpRequest;
import com.wolaitou.content.dto.HelpView;
import com.wolaitou.content.service.ContentService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/contents")
@PreAuthorize("hasRole('ADMIN')")
public class AdminContentController {

    private final ContentService contentService;

    public AdminContentController(ContentService contentService) {
        this.contentService = contentService;
    }

    @GetMapping("/banners")
    public ApiResponse<List<BannerView>> banners() {
        return ApiResponse.ok(contentService.allBanners());
    }

    @PostMapping("/banners")
    public ApiResponse<BannerView> createBanner(@Valid @RequestBody BannerRequest request) {
        return ApiResponse.ok(contentService.createBanner(request));
    }

    @PutMapping("/banners/{id}")
    public ApiResponse<BannerView> updateBanner(@PathVariable Long id,
                                                @Valid @RequestBody BannerRequest request) {
        return ApiResponse.ok(contentService.updateBanner(id, request));
    }

    @DeleteMapping("/banners/{id}")
    public ApiResponse<Void> deleteBanner(@PathVariable Long id) {
        contentService.deleteBanner(id);
        return ApiResponse.ok();
    }

    @GetMapping("/help")
    public ApiResponse<List<HelpView>> help() {
        return ApiResponse.ok(contentService.allHelp());
    }

    @PostMapping("/help")
    public ApiResponse<HelpView> createHelp(@Valid @RequestBody HelpRequest request) {
        return ApiResponse.ok(contentService.createHelp(request));
    }

    @PutMapping("/help/{id}")
    public ApiResponse<HelpView> updateHelp(@PathVariable Long id,
                                            @Valid @RequestBody HelpRequest request) {
        return ApiResponse.ok(contentService.updateHelp(id, request));
    }

    @DeleteMapping("/help/{id}")
    public ApiResponse<Void> deleteHelp(@PathVariable Long id) {
        contentService.deleteHelp(id);
        return ApiResponse.ok();
    }
}
