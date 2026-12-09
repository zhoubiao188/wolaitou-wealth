package com.wolaitou.content.dto;

import java.time.LocalDateTime;

public record BannerView(
        Long id,
        String title,
        String subtitle,
        String imageUrl,
        String linkUrl,
        String tag,
        Integer sortOrder,
        Boolean enabled,
        LocalDateTime createdAt
) {
}
