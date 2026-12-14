package com.Invitation.demo.services;

import com.Invitation.demo.entities.Asset;
import com.Invitation.demo.entities.User;
import com.Invitation.demo.enums.AssetType;
import com.Invitation.demo.repository.AssetRepository;
import com.Invitation.demo.repository.UserRepository;
import com.Invitation.demo.requests.AssetRequest;
import com.Invitation.demo.responses.AssetResponse;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AssetService {

    private final AssetRepository assetRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public AssetResponse show(Long id) {
        return toResponse(findActive(id));
    }

    @Transactional(readOnly = true)
    public List<AssetResponse> index() {
        return assetRepository.findByDeletedAtIsNullOrderByCreatedAtDesc()
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<AssetResponse> findByOwner(Long ownerId) {
        return assetRepository.findByOwnerIdAndDeletedAtIsNullOrderByCreatedAtDesc(ownerId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<AssetResponse> deletedByOwner(Long ownerId) {
        return assetRepository.findByOwnerIdAndDeletedAtIsNotNullOrderByCreatedAtDesc(ownerId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional
    public AssetResponse store(AssetRequest request) {
        if (request.getUrl() == null || request.getUrl().isBlank()) {
            throw new IllegalArgumentException("Asset url is required");
        }
        if (request.getOwnerId() == null) {
            throw new IllegalArgumentException("ownerId is required");
        }
        User owner = userRepository.findById(request.getOwnerId())
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + request.getOwnerId()));

        Asset asset = Asset.builder()
                .owner(owner)
                .url(request.getUrl().trim())
                .contentType(request.getContentType())
                .sizeBytes(request.getSizeBytes())
                .type(request.getType() != null ? request.getType() : AssetType.IMAGE)
                .build();

        return toResponse(assetRepository.save(asset));
    }

    @Transactional
    public AssetResponse update(Long id, AssetRequest request) {
        Asset asset = findActive(id);

        if (request.getUrl() != null) {
            if (request.getUrl().isBlank()) {
                throw new IllegalArgumentException("Asset url cannot be empty");
            }
            asset.setUrl(request.getUrl().trim());
        }
        if (request.getContentType() != null) asset.setContentType(request.getContentType());
        if (request.getSizeBytes() != null) asset.setSizeBytes(request.getSizeBytes());
        if (request.getType() != null) asset.setType(request.getType());

        return toResponse(assetRepository.save(asset));
    }

    @Transactional
    public void softDelete(Long id) {
        Asset asset = findActive(id);
        asset.softDelete();
        assetRepository.save(asset);
    }

    @Transactional
    public void permanentDelete(Long id) {
        Asset asset = assetRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Asset not found: " + id));
        assetRepository.delete(asset);
    }

    @Transactional
    public void restore(Long id) {
        Asset asset = assetRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Asset not found: " + id));
        if (asset.getDeletedAt() == null) {
            throw new IllegalStateException("Asset is not deleted");
        }
        asset.setDeletedAt(null);
        assetRepository.save(asset);
    }

    // ---------- helpers ----------

    private Asset findActive(Long id) {
        return assetRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new EntityNotFoundException("Asset not found: " + id));
    }

    private AssetResponse toResponse(Asset a) {
        return AssetResponse.builder()
                .id(a.getId())
                .ownerId(a.getOwner().getId())
                .url(a.getUrl())
                .contentType(a.getContentType())
                .sizeBytes(a.getSizeBytes())
                .type(a.getType())
                .createdAt(a.getCreatedAt())
                .deletedAt(a.getDeletedAt())
                .build();
    }
}