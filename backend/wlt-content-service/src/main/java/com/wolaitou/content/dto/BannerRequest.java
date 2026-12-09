package com.wolaitou.content.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BannerRequest(
        @NotBlank(message = "标题不能为空")
        @Size(max = 128, message = "标题过长")
        String title,

        @Size(max = 255, message = "副标题过长")
        String subtitle,

        @Size(max = 512, message = "图片地址过长")
        String imageUrl,

        @Size(max = 512, message = "跳转地址过长")
        String linkUrl,

        @Size(max = 32, message = "标签过长")
        String tag,

        Integer sortOrder,
        Boolean enabled
) {
}
