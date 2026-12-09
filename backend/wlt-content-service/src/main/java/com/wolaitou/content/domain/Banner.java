package com.wolaitou.content.domain;

import com.wolaitou.common.jpa.BaseEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "banners")
public class Banner extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 128)
    private String title;

    @Column(length = 255)
    private String subtitle;

    @Column(name = "image_url", length = 512)
    private String imageUrl;

    @Column(name = "link_url", length = 512)
    private String linkUrl;

    @Column(length = 32)
    private String tag;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 0;

    @Column(nullable = false)
    private Boolean enabled = true;
}
