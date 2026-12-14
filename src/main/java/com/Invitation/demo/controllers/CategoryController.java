package com.Invitation.demo.controllers;

import com.Invitation.demo.requests.CategoryRequest;
import com.Invitation.demo.responses.CategoryResponse;
import com.Invitation.demo.services.CategoryService;
import com.Invitation.demo.utils.HttpResponse;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryService categoryService;

    // Get a single Category record
    @QueryMapping
    public CategoryResponse getCategory(@Argument Long categoryId) {
        return categoryService.show(categoryId);
    }

    // Get a single Category record by slug
    @QueryMapping
    public CategoryResponse getCategoryBySlug(@Argument String slug) {
        return categoryService.findBySlug(slug);
    }

    // Get all top-level Category records (children are nested)
    @QueryMapping
    public List<CategoryResponse> getCategories() {
        return categoryService.index();
    }

    // Get all soft-deleted Category records (for restore)
    @QueryMapping
    public List<CategoryResponse> getDeletedCategories() {
        return categoryService.deleted();
    }

    // Add a Category record
    @MutationMapping
    public HttpResponse addCategory(
            @Argument String name,
            @Argument String slug,
            @Argument String coverImageUrl,
            @Argument Integer sortOrder,
            @Argument Long parentId) {
        try {
            categoryService.store(new CategoryRequest(
                    name, slug, coverImageUrl, sortOrder, parentId
            ));
            return new HttpResponse(true, "Category created successfully", HttpStatus.CREATED);
        } catch (EntityNotFoundException | IllegalArgumentException e) {
            return new HttpResponse(false, "Failed to create Category: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Update a Category record (null arguments are left unchanged)
    @MutationMapping
    public HttpResponse updateCategory(
            @Argument Long categoryId,
            @Argument String name,
            @Argument String slug,
            @Argument String coverImageUrl,
            @Argument Integer sortOrder,
            @Argument Long parentId) {
        try {
            categoryService.update(categoryId, new CategoryRequest(
                    name, slug, coverImageUrl, sortOrder, parentId
            ));
            return new HttpResponse(true, "Category updated successfully", HttpStatus.OK);
        } catch (EntityNotFoundException | IllegalArgumentException e) {
            return new HttpResponse(false, "Failed to update Category: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Soft-delete a Category
    @MutationMapping
    public HttpResponse deleteCategory(@Argument Long categoryId) {
        try {
            categoryService.softDelete(categoryId);
            return new HttpResponse(true, "Category soft-deleted successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Category not found: " + e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (IllegalStateException e) {
            return new HttpResponse(false, "Failed to delete Category: " + e.getMessage(), HttpStatus.CONFLICT);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Permanently delete a Category record
    @MutationMapping
    public HttpResponse permanentDeleteCategory(@Argument Long categoryId) {
        try {
            categoryService.permanentDelete(categoryId);
            return new HttpResponse(true, "Category deleted successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Failed to delete Category: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (IllegalStateException e) {
            return new HttpResponse(false, "Failed to delete Category: " + e.getMessage(), HttpStatus.CONFLICT);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Restore a deleted Category
    @MutationMapping
    public HttpResponse restoreCategory(@Argument Long categoryId) {
        try {
            categoryService.restore(categoryId);
            return new HttpResponse(true, "Category restored successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Category not found: " + e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (IllegalStateException e) {
            return new HttpResponse(false, "Failed to restore Category: " + e.getMessage(), HttpStatus.CONFLICT);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}