package com.Invitation.demo.repository;

import com.Invitation.demo.entities.Category;
import org.springframework.data.repository.CrudRepository;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends CrudRepository<Category, Long> {
    List<Category> findByParentIsNullAndDeletedAtIsNullOrderBySortOrderAsc();

    List<Category> findByDeletedAtIsNotNull();

    Optional<Category> findBySlugAndDeletedAtIsNull(String slug);

    Optional<Category> findByIdAndDeletedAtIsNull(Long id);

    boolean existsBySlug(String slug);
    boolean existsBySlugAndIdNot(String slug, Long id);
}
