package com.Invitation.demo.repository;

import com.Invitation.demo.entities.Guest;
import com.Invitation.demo.enums.GuestStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GuestRepository extends JpaRepository<Guest, Long> {
    Optional<Guest> findByIdAndDeletedAtIsNull(Long id);
    Optional<Guest> findByInviteToken(String inviteToken);
    List<Guest> findByEventIdAndDeletedAtIsNullOrderByNameAsc(Long eventId);
    List<Guest> findByEventIdAndStatusAndDeletedAtIsNullOrderByNameAsc(Long eventId, GuestStatus status);
    List<Guest> findByEventIdAndDeletedAtIsNotNullOrderByNameAsc(Long eventId);
    boolean existsByEventIdAndEmail(Long eventId, String email);
    boolean existsByEventIdAndEmailAndIdNot(Long eventId, String email, Long id);
    boolean existsByInviteToken(String inviteToken);
    long countByEventIdAndDeletedAtIsNull(Long eventId);
}