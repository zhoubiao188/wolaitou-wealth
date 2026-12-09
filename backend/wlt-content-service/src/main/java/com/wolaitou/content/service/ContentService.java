package com.wolaitou.content.service;

import com.wolaitou.common.exception.BusinessException;
import com.wolaitou.content.domain.Banner;
import com.wolaitou.content.domain.HelpArticle;
import com.wolaitou.content.dto.BannerRequest;
import com.wolaitou.content.dto.BannerView;
import com.wolaitou.content.dto.HelpRequest;
import com.wolaitou.content.dto.HelpView;
import com.wolaitou.content.repository.BannerRepository;
import com.wolaitou.content.repository.HelpArticleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class ContentService {

    private final BannerRepository bannerRepository;
    private final HelpArticleRepository helpArticleRepository;

    public ContentService(BannerRepository bannerRepository, HelpArticleRepository helpArticleRepository) {
        this.bannerRepository = bannerRepository;
        this.helpArticleRepository = helpArticleRepository;
    }

    public List<BannerView> banners() {
        return bannerRepository.findByEnabledTrueOrderBySortOrderAscIdAsc().stream().map(this::toView).toList();
    }

    public List<BannerView> allBanners() {
        return bannerRepository.findAllByOrderBySortOrderAscIdAsc().stream().map(this::toView).toList();
    }

    @Transactional
    public BannerView createBanner(BannerRequest request) {
        Banner banner = new Banner();
        apply(banner, request);
        return toView(bannerRepository.save(banner));
    }

    @Transactional
    public BannerView updateBanner(Long id, BannerRequest request) {
        Banner banner = bannerRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("轮播图不存在"));
        apply(banner, request);
        return toView(bannerRepository.save(banner));
    }

    @Transactional
    public void deleteBanner(Long id) {
        if (!bannerRepository.existsById(id)) {
            throw BusinessException.notFound("轮播图不存在");
        }
        bannerRepository.deleteById(id);
    }

    public List<HelpView> help(String category) {
        List<HelpArticle> articles = StringUtils.hasText(category)
                ? helpArticleRepository.findByEnabledTrueAndCategoryOrderBySortOrderAscIdAsc(category.trim())
                : helpArticleRepository.findByEnabledTrueOrderByCategoryAscSortOrderAscIdAsc();
        return articles.stream().map(this::toView).toList();
    }

    public List<HelpView> allHelp() {
        return helpArticleRepository.findAllByOrderByCategoryAscSortOrderAscIdAsc()
                .stream().map(this::toView).toList();
    }

    public List<String> helpCategories() {
        return helpArticleRepository.findEnabledCategories();
    }

    @Transactional
    public HelpView createHelp(HelpRequest request) {
        HelpArticle article = new HelpArticle();
        apply(article, request);
        return toView(helpArticleRepository.save(article));
    }

    @Transactional
    public HelpView updateHelp(Long id, HelpRequest request) {
        HelpArticle article = helpArticleRepository.findById(id)
                .orElseThrow(() -> BusinessException.notFound("帮助文章不存在"));
        apply(article, request);
        return toView(helpArticleRepository.save(article));
    }

    @Transactional
    public void deleteHelp(Long id) {
        if (!helpArticleRepository.existsById(id)) {
            throw BusinessException.notFound("帮助文章不存在");
        }
        helpArticleRepository.deleteById(id);
    }

    private void apply(Banner banner, BannerRequest request) {
        banner.setTitle(request.title().trim());
        banner.setSubtitle(request.subtitle());
        banner.setImageUrl(request.imageUrl());
        banner.setLinkUrl(request.linkUrl());
        banner.setTag(request.tag());
        banner.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
        banner.setEnabled(request.enabled() == null || request.enabled());
    }

    private void apply(HelpArticle article, HelpRequest request) {
        article.setCategory(request.category().trim());
        article.setQuestion(request.question().trim());
        article.setAnswer(request.answer().trim());
        article.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
        article.setEnabled(request.enabled() == null || request.enabled());
    }

    private BannerView toView(Banner banner) {
        return new BannerView(
                banner.getId(), banner.getTitle(), banner.getSubtitle(), banner.getImageUrl(),
                banner.getLinkUrl(), banner.getTag(), banner.getSortOrder(), banner.getEnabled(),
                banner.getCreatedAt());
    }

    private HelpView toView(HelpArticle article) {
        return new HelpView(
                article.getId(), article.getCategory(), article.getQuestion(), article.getAnswer(),
                article.getSortOrder(), article.getEnabled(), article.getCreatedAt());
    }
}
