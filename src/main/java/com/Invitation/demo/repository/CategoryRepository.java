package com.Invitation.demo.repository;

import com.Invitation.demo.entities.Category;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    Optional<Category> findByIdAndDeletedAtIsNull(Long id);
    Optional<Category> findBySlugAndDeletedAtIsNull(String slug);
    List<Category> findByParentIsNullAndDeletedAtIsNullOrderBySortOrderAsc();
    List<Category> findByDeletedAtIsNotNull();
    boolean existsBySlug(String slug);
    boolean existsBySlugAndIdNot(String slug, Long id);
}