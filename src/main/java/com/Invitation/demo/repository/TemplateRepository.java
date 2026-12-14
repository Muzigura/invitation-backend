package com.Invitation.demo.repository;

import com.Invitation.demo.entities.Template;
import com.Invitation.demo.enums.TemplateStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface TemplateRepository extends JpaRepository<Template, Long> {

    Optional<Template> findByIdAndDeletedAtIsNull(Long id);

    Optional<Template> findBySlugAndStatusAndDeletedAtIsNull(String slug, TemplateStatus status);

    List<Template> findByDeletedAtIsNullOrderByCreatedAtDesc();

    List<Template> findByStatusAndDeletedAtIsNullOrderByCreatedAtDesc(TemplateStatus status);

    List<Template> findByDeletedAtIsNotNullOrderByCreatedAtDesc();

    boolean existsBySlug(String slug);

    boolean existsBySlugAndIdNot(String slug, Long id);

    boolean existsByCategoryIdAndDeletedAtIsNull(Long categoryId);

    @Query("select t from Template t " +
            "where t.status = :status and t.deletedAt is null and t.category.deletedAt is null " +
            "and (:categorySlug is null or t.category.slug = :categorySlug) " +
            "and (:premium is null or t.premium = :premium)")
    Page<Template> searchPublished(@Param("status") TemplateStatus status,
                                   @Param("categorySlug") String categorySlug,
                                   @Param("premium") Boolean premium,
                                   Pageable pageable);
}