package com.Invitation.demo.repository;

import com.Invitation.demo.entities.Message;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface MessageRepository extends JpaRepository<Message, Long> {

    Optional<Message> findByIdAndDeletedAtIsNull(Long id);

    List<Message> findByEventIdAndDeletedAtIsNullOrderByCreatedAtAsc(Long eventId);

    List<Message> findByEventIdAndDeletedAtIsNotNullOrderByCreatedAtAsc(Long eventId);

    long countByGuestIdAndCreatedAtAfter(Long guestId, LocalDateTime after);
}