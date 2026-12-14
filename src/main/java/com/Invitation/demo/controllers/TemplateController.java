package com.Invitation.demo.controllers;

import com.Invitation.demo.enums.TemplateStatus;
import com.Invitation.demo.requests.TemplateRequest;
import com.Invitation.demo.responses.TemplateResponse;
import com.Invitation.demo.services.TemplateService;
import com.Invitation.demo.utils.HttpResponse;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Controller
@RequiredArgsConstructor
public class TemplateController {

    private final TemplateService templateService;

    // Get a single Template record (admin view: any status, full design)
    @QueryMapping
    public TemplateResponse getTemplate(@Argument Long templateId) {
        return templateService.show(templateId);
    }

    // Get a single PUBLISHED Template by slug (public view: premium designs are hidden)
    @QueryMapping
    public TemplateResponse getTemplateBySlug(@Argument String slug) {
        return templateService.findBySlug(slug);
    }

    // Get all Template records (admin view, optionally filtered by status)
    @QueryMapping
    public List<TemplateResponse> getTemplates(@Argument TemplateStatus status) {
        return templateService.index(status);
    }

    // Get PUBLISHED Template records for the gallery (public view, paged)
    @QueryMapping
    public List<TemplateResponse> getPublishedTemplates(
            @Argument String categorySlug,
            @Argument Boolean premium,
            @Argument Integer page,
            @Argument Integer size) {
        return templateService.published(categorySlug, premium, page, size);
    }

    // Get all soft-deleted Template records (for restore)
    @QueryMapping
    public List<TemplateResponse> getDeletedTemplates() {
        return templateService.deleted();
    }

    // Add a Template record (always created as DRAFT)
    @MutationMapping
    public HttpResponse addTemplate(
            @Argument String title,
            @Argument String slug,
            @Argument Long categoryId,
            @Argument String previewUrl,
            @Argument Boolean premium,
            @Argument Double price,
            @Argument Map<String, Object> designJson) {
        try {
            templateService.store(new TemplateRequest(
                    title, slug, categoryId, previewUrl, premium,
                    price != null ? BigDecimal.valueOf(price) : null,
                    designJson
            ));
            return new HttpResponse(true, "Template created successfully", HttpStatus.CREATED);
        } catch (EntityNotFoundException | IllegalArgumentException e) {
            return new HttpResponse(false, "Failed to create Template: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Update a Template record (null arguments are left unchanged; blank clears previewUrl)
    @MutationMapping
    public HttpResponse updateTemplate(
            @Argument Long templateId,
            @Argument String title,
            @Argument String slug,
            @Argument Long categoryId,
            @Argument String previewUrl,
            @Argument Boolean premium,
            @Argument Double price,
            @Argument Map<String, Object> designJson) {
        try {
            templateService.update(templateId, new TemplateRequest(
                    title, slug, categoryId, previewUrl, premium,
                    price != null ? BigDecimal.valueOf(price) : null,
                    designJson
            ));
            return new HttpResponse(true, "Template updated successfully", HttpStatus.OK);
        } catch (EntityNotFoundException | IllegalArgumentException e) {
            return new HttpResponse(false, "Failed to update Template: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Publish a Template (DRAFT or ARCHIVED -> PUBLISHED)
    @MutationMapping
    public HttpResponse publishTemplate(@Argument Long templateId) {
        try {
            templateService.publish(templateId);
            return new HttpResponse(true, "Template published successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Template not found: " + e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (IllegalArgumentException e) {
            return new HttpResponse(false, "Failed to publish Template: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (IllegalStateException e) {
            return new HttpResponse(false, "Failed to publish Template: " + e.getMessage(), HttpStatus.CONFLICT);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Archive a Template (hidden from the gallery; existing invitations are not affected)
    @MutationMapping
    public HttpResponse archiveTemplate(@Argument Long templateId) {
        try {
            templateService.archive(templateId);
            return new HttpResponse(true, "Template archived successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Template not found: " + e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (IllegalStateException e) {
            return new HttpResponse(false, "Failed to archive Template: " + e.getMessage(), HttpStatus.CONFLICT);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Soft-delete a Template
    @MutationMapping
    public HttpResponse deleteTemplate(@Argument Long templateId) {
        try {
            templateService.softDelete(templateId);
            return new HttpResponse(true, "Template soft-deleted successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Template not found: " + e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Permanently delete a Template record (must be soft-deleted first; not if invitations or orders use it)
    @MutationMapping
    public HttpResponse permanentDeleteTemplate(@Argument Long templateId) {
        try {
            templateService.permanentDelete(templateId);
            return new HttpResponse(true, "Template deleted successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Failed to delete Template: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (IllegalStateException e) {
            return new HttpResponse(false, "Failed to delete Template: " + e.getMessage(), HttpStatus.CONFLICT);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Restore a deleted Template
    @MutationMapping
    public HttpResponse restoreTemplate(@Argument Long templateId) {
        try {
            templateService.restore(templateId);
            return new HttpResponse(true, "Template restored successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Template not found: " + e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (IllegalStateException e) {
            return new HttpResponse(false, "Failed to restore Template: " + e.getMessage(), HttpStatus.CONFLICT);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}