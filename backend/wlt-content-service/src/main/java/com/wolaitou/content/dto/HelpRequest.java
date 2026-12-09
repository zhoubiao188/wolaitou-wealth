package com.wolaitou.content.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record HelpRequest(
        @NotBlank(message = "分类不能为空")
        @Size(max = 64, message = "分类过长")
        String category,

        @NotBlank(message = "问题不能为空")
        @Size(max = 255, message = "问题过长")
        String question,

        @NotBlank(message = "答案不能为空")
        String answer,

        Integer sortOrder,
        Boolean enabled
) {
}
