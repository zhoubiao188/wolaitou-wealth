package com.wolaitou.content.controller;

import com.wolaitou.common.api.ApiResponse;
import com.wolaitou.content.dto.BannerView;
import com.wolaitou.content.dto.HelpView;
import com.wolaitou.content.service.ContentService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/contents")
public class ContentController {

    private final ContentService contentService;

    public ContentController(ContentService contentService) {
        this.contentService = contentService;
    }

    @GetMapping("/banners")
    public ApiResponse<List<BannerView>> banners() {
        return ApiResponse.ok(contentService.banners());
    }

    @GetMapping("/help")
    public ApiResponse<List<HelpView>> help(@RequestParam(required = false) String category) {
        return ApiResponse.ok(contentService.help(category));
    }

    @GetMapping("/help/categories")
    public ApiResponse<List<String>> categories() {
        return ApiResponse.ok(contentService.helpCategories());
    }
}
