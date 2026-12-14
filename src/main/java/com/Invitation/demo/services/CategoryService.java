package com.Invitation.demo.services;

import com.Invitation.demo.entities.Category;
import com.Invitation.demo.repository.CategoryRepository;
import com.Invitation.demo.requests.CategoryRequest;
import com.Invitation.demo.responses.CategoryResponse;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;

    @Transactional(readOnly = true)
    public CategoryResponse show(Long id) {
        return toResponse(findActive(id));
    }

    @Transactional(readOnly = true)
    public CategoryResponse findBySlug(String slug) {
        return categoryRepository.findBySlugAndDeletedAtIsNull(slug)
                .map(this::toResponse)
                .orElseThrow(() -> new EntityNotFoundException("Category not found: " + slug));
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> index() {
        return categoryRepository.findByParentIsNullAndDeletedAtIsNullOrderBySortOrderAsc()
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> deleted() {
        return categoryRepository.findByDeletedAtIsNotNull()
                .stream().map(this::toResponse).toList();
    }

    @Transactional
    public CategoryResponse store(CategoryRequest request) {
        if (request.getName() == null || request.getName().isBlank()) {
            throw new IllegalArgumentException("Category name is required");
        }
        String slug = isBlank(request.getSlug())
                ? slugify(request.getName()) : slugify(request.getSlug());
        if (categoryRepository.existsBySlug(slug)) {
            throw new IllegalArgumentException("Slug already exists: " + slug);
        }

        Category category = Category.builder()
                .name(request.getName().trim())
                .slug(slug)
                .coverImageUrl(request.getCoverImageUrl())
                .sortOrder(request.getSortOrder() != null ? request.getSortOrder() : 0)
                .parent(request.getParentId() != null ? findActive(request.getParentId()) : null)
                .build();

        return toResponse(categoryRepository.save(category));
    }

    @Transactional
    public CategoryResponse update(Long id, CategoryRequest request) {
        Category category = findActive(id);

        if (!isBlank(request.getName())) {
            category.setName(request.getName().trim());
        }
        if (!isBlank(request.getSlug())) {
            String slug = slugify(request.getSlug());
            if (categoryRepository.existsBySlugAndIdNot(slug, id)) {
                throw new IllegalArgumentException("Slug already exists: " + slug);
            }
            category.setSlug(slug);
        }
        if (request.getCoverImageUrl() != null) category.setCoverImageUrl(request.getCoverImageUrl());
        if (request.getSortOrder() != null) category.setSortOrder(request.getSortOrder());

        if (request.getParentId() != null) {
            Category parent = findActive(request.getParentId());
            // walk up the tree to make sure we don't create a cycle
            for (Category p = parent; p != null; p = p.getParent()) {
                if (p.getId().equals(category.getId())) {
                    throw new IllegalArgumentException("A category cannot be its own ancestor");
                }
            }
            category.setParent(parent);
        }

        return toResponse(categoryRepository.save(category));
    }

    @Transactional
    public void softDelete(Long id) {
        Category category = findActive(id);
        boolean hasActiveChildren = category.getChildren().stream()
                .anyMatch(c -> c.getDeletedAt() == null);
        if (hasActiveChildren) {
            throw new IllegalStateException("Delete or move the sub-categories first");
        }
        category.softDelete();
        categoryRepository.save(category);
    }

    @Transactional
    public void permanentDelete(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Category not found: " + id));
        if (!category.getChildren().isEmpty()) {
            throw new IllegalStateException("Category still has sub-categories");
        }
        if (!category.getTemplates().isEmpty()) {
            throw new IllegalStateException("Category still has templates");
        }
        categoryRepository.delete(category);
    }

    @Transactional
    public void restore(Long id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Category not found: " + id));
        if (category.getDeletedAt() == null) {
            throw new IllegalStateException("Category is not deleted");
        }
        if (category.getParent() != null && category.getParent().getDeletedAt() != null) {
            throw new IllegalStateException("Restore the parent category first");
        }
        category.setDeletedAt(null);
        categoryRepository.save(category);
    }

    // ---------- helpers ----------

    private Category findActive(Long id) {
        return categoryRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new EntityNotFoundException("Category not found: " + id));
    }

    private CategoryResponse toResponse(Category c) {
        List<CategoryResponse> children = c.getChildren().stream()
                .filter(ch -> ch.getDeletedAt() == null)
                .sorted(Comparator.comparing(Category::getSortOrder,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .map(this::toResponse)
                .toList();

        return CategoryResponse.builder()
                .id(c.getId())
                .name(c.getName())
                .slug(c.getSlug())
                .coverImageUrl(c.getCoverImageUrl())
                .sortOrder(c.getSortOrder())
                .parentId(c.getParent() != null ? c.getParent().getId() : null)
                .children(children)
                .createdAt(c.getCreatedAt())
                .deletedAt(c.getDeletedAt())
                .build();
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private String slugify(String text) {
        String s = Normalizer.normalize(text, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
        if (s.isEmpty()) throw new IllegalArgumentException("Invalid slug");
        return s;
    }
}