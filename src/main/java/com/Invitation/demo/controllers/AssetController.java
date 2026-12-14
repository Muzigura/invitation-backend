package com.Invitation.demo.controllers;

import com.Invitation.demo.enums.AssetType;
import com.Invitation.demo.requests.AssetRequest;
import com.Invitation.demo.responses.AssetResponse;
import com.Invitation.demo.services.AssetService;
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
public class AssetController {

    private final AssetService assetService;

    // Get a single Asset record
    @QueryMapping
    public AssetResponse getAsset(@Argument Long assetId) {
        return assetService.show(assetId);
    }

    // Get all Asset records
    @QueryMapping
    public List<AssetResponse> getAssets() {
        return assetService.index();
    }

    // Get all Asset records by owner
    @QueryMapping
    public List<AssetResponse> getAssetsByOwner(@Argument Long ownerId) {
        return assetService.findByOwner(ownerId);
    }

    // Get all soft-deleted Asset records by owner (for restore)
    @QueryMapping
    public List<AssetResponse> getDeletedAssetsByOwner(@Argument Long ownerId) {
        return assetService.deletedByOwner(ownerId);
    }

    // Add an Asset record (the file is already uploaded, e.g. to S3/R2 via a presigned URL)
    @MutationMapping
    public HttpResponse addAsset(
            @Argument Long ownerId,
            @Argument String url,
            @Argument String contentType,
            @Argument Long sizeBytes,
            @Argument AssetType type) {
        try {
            assetService.store(new AssetRequest(
                    ownerId, url, contentType, sizeBytes, type
            ));
            return new HttpResponse(true, "Asset created successfully", HttpStatus.CREATED);
        } catch (EntityNotFoundException | IllegalArgumentException e) {
            return new HttpResponse(false, "Failed to create Asset: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Update an Asset record (null arguments are left unchanged)
    @MutationMapping
    public HttpResponse updateAsset(
            @Argument Long assetId,
            @Argument String url,
            @Argument String contentType,
            @Argument Long sizeBytes,
            @Argument AssetType type) {
        try {
            assetService.update(assetId, new AssetRequest(
                    null, url, contentType, sizeBytes, type
            ));
            return new HttpResponse(true, "Asset updated successfully", HttpStatus.OK);
        } catch (EntityNotFoundException | IllegalArgumentException e) {
            return new HttpResponse(false, "Failed to update Asset: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Soft-delete an Asset
    @MutationMapping
    public HttpResponse deleteAsset(@Argument Long assetId) {
        try {
            assetService.softDelete(assetId);
            return new HttpResponse(true, "Asset soft-deleted successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Asset not found: " + e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Permanently delete an Asset record
    @MutationMapping
    public HttpResponse permanentDeleteAsset(@Argument Long assetId) {
        try {
            assetService.permanentDelete(assetId);
            return new HttpResponse(true, "Asset deleted successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Failed to delete Asset: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Restore a deleted Asset
    @MutationMapping
    public HttpResponse restoreAsset(@Argument Long assetId) {
        try {
            assetService.restore(assetId);
            return new HttpResponse(true, "Asset restored successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Asset not found: " + e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (IllegalStateException e) {
            return new HttpResponse(false, "Failed to restore Asset: " + e.getMessage(), HttpStatus.CONFLICT);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}