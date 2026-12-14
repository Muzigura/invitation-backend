package com.Invitation.demo.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@Entity
@Table(name = "envelopes")
public class Envelope {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "outer_color")
    private String outerColor;

    @Column(name = "liner_image_url")
    private String linerImageUrl;

    @Column(name = "preview_url")
    private String previewUrl;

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
