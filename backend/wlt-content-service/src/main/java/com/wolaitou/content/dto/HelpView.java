package com.wolaitou.content.dto;

import java.time.LocalDateTime;

public record HelpView(
        Long id,
        String category,
        String question,
        String answer,
        Integer sortOrder,
        Boolean enabled,
        LocalDateTime createdAt
) {
}
