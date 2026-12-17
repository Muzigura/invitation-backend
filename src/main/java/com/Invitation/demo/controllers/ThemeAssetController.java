package com.Invitation.demo.controllers;

import com.Invitation.demo.enums.ThemeAssetType;
import com.Invitation.demo.requests.ThemeAssetRequest;
import com.Invitation.demo.responses.ThemeAssetResponse;
import com.Invitation.demo.services.ThemeAssetService;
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
public class ThemeAssetController {

    private final ThemeAssetService themeAssetService;

    // Get a single ThemeAsset record
    @QueryMapping
    public ThemeAssetResponse getThemeAsset(@Argument Long themeAssetId) {
        return themeAssetService.show(themeAssetId);
    }

    // Get all ThemeAsset records (optionally filtered by type: FONT, COLOR_PALETTE, BACKGROUND, STICKER)
    @QueryMapping
    public List<ThemeAssetResponse> getThemeAssets(@Argument ThemeAssetType type) {
        return themeAssetService.index(type);
    }

    // Get all soft-deleted ThemeAsset records (for restore)
    @QueryMapping
    public List<ThemeAssetResponse> getDeletedThemeAssets() {
        return themeAssetService.deleted();
    }

    // Add a ThemeAsset record
    @MutationMapping
    public HttpResponse addThemeAsset(
            @Argument ThemeAssetType type,
            @Argument String name,
            @Argument String assetUrl) {
        try {
            themeAssetService.store(new ThemeAssetRequest(
                    type, name, assetUrl
            ));
            return new HttpResponse(true, "ThemeAsset created successfully", HttpStatus.CREATED);
        } catch (EntityNotFoundException | IllegalArgumentException e) {
            return new HttpResponse(false, "Failed to create ThemeAsset: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Update a ThemeAsset record (null arguments are left unchanged)
    @MutationMapping
    public HttpResponse updateThemeAsset(
            @Argument Long themeAssetId,
            @Argument ThemeAssetType type,
            @Argument String name,
            @Argument String assetUrl) {
        try {
            themeAssetService.update(themeAssetId, new ThemeAssetRequest(
                    type, name, assetUrl
            ));
            return new HttpResponse(true, "ThemeAsset updated successfully", HttpStatus.OK);
        } catch (EntityNotFoundException | IllegalArgumentException e) {
            return new HttpResponse(false, "Failed to update ThemeAsset: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Soft-delete a ThemeAsset (hidden from the editor; existing designs keep working)
    @MutationMapping
    public HttpResponse deleteThemeAsset(@Argument Long themeAssetId) {
        try {
            themeAssetService.softDelete(themeAssetId);
            return new HttpResponse(true, "ThemeAsset soft-deleted successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "ThemeAsset not found: " + e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Permanently delete a ThemeAsset record (must be soft-deleted first)
    @MutationMapping
    public HttpResponse permanentDeleteThemeAsset(@Argument Long themeAssetId) {
        try {
            themeAssetService.permanentDelete(themeAssetId);
            return new HttpResponse(true, "ThemeAsset deleted successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Failed to delete ThemeAsset: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (IllegalStateException e) {
            return new HttpResponse(false, "Failed to delete ThemeAsset: " + e.getMessage(), HttpStatus.CONFLICT);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Restore a deleted ThemeAsset
    @MutationMapping
    public HttpResponse restoreThemeAsset(@Argument Long themeAssetId) {
        try {
            themeAssetService.restore(themeAssetId);
            return new HttpResponse(true, "ThemeAsset restored successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "ThemeAsset not found: " + e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (IllegalStateException e) {
            return new HttpResponse(false, "Failed to restore ThemeAsset: " + e.getMessage(), HttpStatus.CONFLICT);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}