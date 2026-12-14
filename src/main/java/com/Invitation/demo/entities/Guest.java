package com.Invitation.demo.entities;

import jakarta.persistence.*;
import lombok.*;

import com.Invitation.demo.enums.GuestStatus;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@EqualsAndHashCode(exclude = {"event", "rsvp"})
@ToString(exclude = {"event", "rsvp"})
@Entity
@Table(name = "guests", uniqueConstraints =
        @UniqueConstraint(columnNames = {"event_id", "email"}))
public class Guest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "email")
    private String email;

    @Column(name = "phone")
    private String phone;

    // per-guest link token for RSVP and open tracking
    @Column(name = "invite_token", nullable = false, unique = true)
    private String inviteToken;

    @Column(name = "plus_ones_allowed")
    @Builder.Default
    private int plusOnesAllowed = 0;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    @Builder.Default
    private GuestStatus status = GuestStatus.PENDING;

    @Column(name = "last_emailed_at")
    private LocalDateTime lastEmailedAt;

    @Column(name = "opened_at")
    private LocalDateTime openedAt;

    @OneToOne(mappedBy = "guest", cascade = CascadeType.ALL, orphanRemoval = true)
    private Rsvp rsvp;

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
