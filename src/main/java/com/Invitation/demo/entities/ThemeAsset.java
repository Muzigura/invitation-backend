package com.Invitation.demo.entities;

import jakarta.persistence.*;
import lombok.*;

import com.Invitation.demo.enums.ThemeAssetType;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Entity
@Table(name = "theme_assets")
public class ThemeAsset {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false)
    private ThemeAssetType type;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "asset_url")
    private String assetUrl;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "deleted_at")
    private LocalDateTime deletedAt;

    public void softDelete() {
        this.deletedAt = LocalDateTime.now();
    }

    @PrePersist
    public void preSave() {
        if (this.createdAt == null) this.createdAt = LocalDateTime.now();
    }
}
