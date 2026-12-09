package com.wolaitou.content.repository;

import com.wolaitou.content.domain.HelpArticle;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface HelpArticleRepository extends JpaRepository<HelpArticle, Long> {

    List<HelpArticle> findByEnabledTrueOrderByCategoryAscSortOrderAscIdAsc();

    List<HelpArticle> findByEnabledTrueAndCategoryOrderBySortOrderAscIdAsc(String category);

    List<HelpArticle> findAllByOrderByCategoryAscSortOrderAscIdAsc();

    @Query("select distinct h.category from HelpArticle h where h.enabled = true order by h.category")
    List<String> findEnabledCategories();
}
