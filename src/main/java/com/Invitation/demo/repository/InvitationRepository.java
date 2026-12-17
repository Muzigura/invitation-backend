package com.Invitation.demo.repository;

import com.Invitation.demo.entities.Invitation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface InvitationRepository extends JpaRepository<Invitation, Long> {
    Optional<Invitation> findByIdAndDeletedAtIsNull(Long id);
    Optional<Invitation> findByPublicSlug(String publicSlug);
    Optional<Invitation> findByEventIdAndDeletedAtIsNull(Long eventId);
    Optional<Invitation> findByEventIdAndDeletedAtIsNotNull(Long eventId);
    boolean existsByEventId(Long eventId);
    boolean existsByPublicSlug(String publicSlug);
    boolean existsByEnvelopeId(Long envelopeId);
    boolean existsByTemplateId(Long templateId);
}