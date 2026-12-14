package com.Invitation.demo.services;

import com.Invitation.demo.entities.ThemeAsset;
import com.Invitation.demo.enums.ThemeAssetType;
import com.Invitation.demo.repository.ThemeAssetRepository;
import com.Invitation.demo.requests.ThemeAssetRequest;
import com.Invitation.demo.responses.ThemeAssetResponse;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class ThemeAssetService {

    private static final int MAX_NAME_LENGTH = 100;
    private static final int MAX_URL_LENGTH = 2048;
    private static final int MIN_PALETTE_COLORS = 2;
    private static final int MAX_PALETTE_COLORS = 8;
    private static final Pattern URL = Pattern.compile("^https?://\\S+$");
    private static final Pattern HEX_COLOR = Pattern.compile("^#[0-9a-fA-F]{6}$");

    private final ThemeAssetRepository themeAssetRepository;

    @Transactional(readOnly = true)
    public ThemeAssetResponse show(Long id) {
        return toResponse(findActive(id));
    }

    @Transactional(readOnly = true)
    public List<ThemeAssetResponse> index(ThemeAssetType type) {
        List<ThemeAsset> assets = type == null
                ? themeAssetRepository.findByDeletedAtIsNullOrderByNameAsc()
                : themeAssetRepository.findByTypeAndDeletedAtIsNullOrderByNameAsc(type);
        return assets.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ThemeAssetResponse> deleted() {
        return themeAssetRepository.findByDeletedAtIsNotNullOrderByNameAsc()
                .stream().map(this::toResponse).toList();
    }

    @Transactional
    public ThemeAssetResponse store(ThemeAssetRequest request) {
        if (request.getType() == null) {
            throw new IllegalArgumentException("type is required (FONT, COLOR_PALETTE, BACKGROUND or STICKER)");
        }
        String name = validateName(request.getName());
        String value = validateValue(request.getType(), request.getAssetUrl());

        if (themeAssetRepository.existsByTypeAndNameIgnoreCaseAndDeletedAtIsNull(request.getType(), name)) {
            throw new IllegalArgumentException("A " + request.getType() + " named \"" + name + "\" already exists");
        }

        ThemeAsset asset = ThemeAsset.builder()
                .type(request.getType())
                .name(name)
                .assetUrl(value)
                .build();

        return toResponse(themeAssetRepository.save(asset));
    }

    @Transactional
    public ThemeAssetResponse update(Long id, ThemeAssetRequest request) {
        ThemeAsset asset = findActive(id);

        // validate the asset as it will be after this update (type, name and value belong together)
        ThemeAssetType type = request.getType() != null ? request.getType() : asset.getType();
        String name = request.getName() != null ? validateName(request.getName()) : asset.getName();
        String value = validateValue(type, request.getAssetUrl() != null ? request.getAssetUrl() : asset.getAssetUrl());

        if (themeAssetRepository.existsByTypeAndNameIgnoreCaseAndIdNotAndDeletedAtIsNull(type, name, id)) {
            throw new IllegalArgumentException("A " + type + " named \"" + name + "\" already exists");
        }

        asset.setType(type);
        asset.setName(name);
        asset.setAssetUrl(value);

        return toResponse(themeAssetRepository.save(asset));
    }

    @Transactional
    public void softDelete(Long id) {
        ThemeAsset asset = findActive(id);
        asset.softDelete();
        themeAssetRepository.save(asset);
    }

    @Transactional
    public void permanentDelete(Long id) {
        ThemeAsset asset = themeAssetRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("ThemeAsset not found: " + id));
        if (asset.getDeletedAt() == null) {
            throw new IllegalStateException("Soft-delete the theme asset first");
        }
        // TODO: also delete the stored file (S3 / R2 / MinIO), unless a template or invitation design still uses its URL
        themeAssetRepository.delete(asset);
    }

    @Transactional
    public void restore(Long id) {
        ThemeAsset asset = themeAssetRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("ThemeAsset not found: " + id));
        if (asset.getDeletedAt() == null) {
            throw new IllegalStateException("ThemeAsset is not deleted");
        }
        if (themeAssetRepository.existsByTypeAndNameIgnoreCaseAndIdNotAndDeletedAtIsNull(
                asset.getType(), asset.getName(), id)) {
            throw new IllegalStateException(
                    "Another " + asset.getType() + " with this name exists now; rename one of them first");
        }
        asset.setDeletedAt(null);
        themeAssetRepository.save(asset);
    }

    // ---------- helpers ----------

    private ThemeAsset findActive(Long id) {
        return themeAssetRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new EntityNotFoundException("ThemeAsset not found: " + id));
    }

    private String validateName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("ThemeAsset name is required");
        }
        String trimmed = name.trim();
        if (trimmed.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("Name is too long (max " + MAX_NAME_LENGTH + " characters)");
        }
        return trimmed;
    }

    // FONT, BACKGROUND, STICKER: an http(s) URL of the uploaded file
    // COLOR_PALETTE: 2-8 hex colors separated by commas, e.g. "#1A1A1A,#C9A24D,#F5F0E1"
    private String validateValue(ThemeAssetType type, String value) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(type == ThemeAssetType.COLOR_PALETTE
                    ? "A color palette needs its colors in assetUrl (e.g. #1A1A1A,#C9A24D)"
                    : "assetUrl is required");
        }
        String trimmed = value.trim();

        if (type == ThemeAssetType.COLOR_PALETTE) {
            String[] colors = trimmed.split("\\s*,\\s*");
            if (colors.length < MIN_PALETTE_COLORS || colors.length > MAX_PALETTE_COLORS) {
                throw new IllegalArgumentException(
                        "A palette needs " + MIN_PALETTE_COLORS + " to " + MAX_PALETTE_COLORS + " colors");
            }
            for (String color : colors) {
                if (!HEX_COLOR.matcher(color).matches()) {
                    throw new IllegalArgumentException("Invalid color \"" + color + "\" (use #RRGGBB)");
                }
            }
            return String.join(",", Arrays.stream(colors).map(c -> c.toUpperCase(Locale.ROOT)).toList());
        }

        if (trimmed.length() > MAX_URL_LENGTH || !URL.matcher(trimmed).matches()) {
            throw new IllegalArgumentException("assetUrl must be a valid http(s) URL");
        }
        return trimmed;
    }

    private ThemeAssetResponse toResponse(ThemeAsset a) {
        List<String> colors = a.getType() == ThemeAssetType.COLOR_PALETTE && a.getAssetUrl() != null
                ? Arrays.asList(a.getAssetUrl().split(","))
                : List.of();

        return ThemeAssetResponse.builder()
                .id(a.getId())
                .type(a.getType())
                .name(a.getName())
                .assetUrl(a.getAssetUrl())
                .colors(colors)
                .createdAt(a.getCreatedAt())
                .deletedAt(a.getDeletedAt())
                .build();
    }
}