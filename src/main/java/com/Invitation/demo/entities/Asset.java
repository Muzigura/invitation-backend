package com.Invitation.demo.entities;

import jakarta.persistence.*;
import lombok.*;

import com.Invitation.demo.enums.AssetType;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@EqualsAndHashCode(exclude = {"owner"})
@ToString(exclude = {"owner"})
@Entity
@Table(name = "assets")
public class Asset {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Column(name = "url", nullable = false)
    private String url;

    @Column(name = "content_type")
    private String contentType;

    @Column(name = "size_bytes")
    private Long sizeBytes;

    @Enumerated(EnumType.STRING)
    @Column(name = "type")
    @Builder.Default
    private AssetType type = AssetType.IMAGE;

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
