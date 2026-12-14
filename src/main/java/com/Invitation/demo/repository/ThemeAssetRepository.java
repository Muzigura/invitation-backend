package com.Invitation.demo.repository;

import com.Invitation.demo.entities.ThemeAsset;
import com.Invitation.demo.enums.ThemeAssetType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ThemeAssetRepository extends JpaRepository<ThemeAsset, Long> {

    Optional<ThemeAsset> findByIdAndDeletedAtIsNull(Long id);

    List<ThemeAsset> findByDeletedAtIsNullOrderByNameAsc();

    List<ThemeAsset> findByTypeAndDeletedAtIsNullOrderByNameAsc(ThemeAssetType type);

    List<ThemeAsset> findByDeletedAtIsNotNullOrderByNameAsc();

    boolean existsByTypeAndNameIgnoreCaseAndDeletedAtIsNull(ThemeAssetType type, String name);

    boolean existsByTypeAndNameIgnoreCaseAndIdNotAndDeletedAtIsNull(ThemeAssetType type, String name, Long id);
}