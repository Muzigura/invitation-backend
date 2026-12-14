package com.Invitation.demo.repository;

import com.Invitation.demo.entities.Asset;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AssetRepository extends JpaRepository<Asset, Long> {

    List<Asset> findByDeletedAtIsNullOrderByCreatedAtDesc();

    List<Asset> findByOwnerIdAndDeletedAtIsNullOrderByCreatedAtDesc(Long ownerId);

    List<Asset> findByOwnerIdAndDeletedAtIsNotNullOrderByCreatedAtDesc(Long ownerId);

    Optional<Asset> findByIdAndDeletedAtIsNull(Long id);

    boolean existsByOwnerId(Long ownerId);
}