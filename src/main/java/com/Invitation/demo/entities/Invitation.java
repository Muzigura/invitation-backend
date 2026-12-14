package com.Invitation.demo.entities;

import jakarta.persistence.*;
import lombok.*;

import com.Invitation.demo.enums.InvitationStatus;
import java.time.LocalDateTime;
import java.util.Map;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@EqualsAndHashCode(exclude = {"event", "template", "envelope"})
@ToString(exclude = {"event", "template", "envelope"})
@Entity
@Table(name = "invitations")
public class Invitation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false, unique = true)
    private Event event;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "template_id")
    private Template template;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "envelope_id")
    private Envelope envelope;

    // copy of template.designJson plus the host's edits
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "design_json", columnDefinition = "jsonb")
    private Map<String, Object> designJson;

    // static PNG for emails and link previews
    @Column(name = "rendered_image_url")
    private String renderedImageUrl;

    // random, unguessable (SecureRandom, ~16 URL-safe chars)
    @Column(name = "public_slug", nullable = false, unique = true)
    private String publicSlug;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    @Builder.Default
    private InvitationStatus status = InvitationStatus.DRAFT;

    @Column(name = "sent_at")
    private LocalDateTime sentAt;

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