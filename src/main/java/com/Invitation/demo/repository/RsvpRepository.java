package com.Invitation.demo.repository;

import com.Invitation.demo.entities.Rsvp;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface RsvpRepository extends JpaRepository<Rsvp, Long> {

    Optional<Rsvp> findByIdAndDeletedAtIsNull(Long id);

    Optional<Rsvp> findByGuestId(Long guestId);

    Optional<Rsvp> findByGuestIdAndDeletedAtIsNull(Long guestId);

    List<Rsvp> findByGuestEventIdAndDeletedAtIsNullOrderByRespondedAtDesc(Long eventId);

    List<Rsvp> findByGuestEventIdAndDeletedAtIsNotNullOrderByRespondedAtDesc(Long eventId);
}