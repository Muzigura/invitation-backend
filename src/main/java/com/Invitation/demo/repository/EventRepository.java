package com.Invitation.demo.repository;

import com.Invitation.demo.entities.Event;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EventRepository extends JpaRepository<Event, Long> {

    Optional<Event> findByIdAndDeletedAtIsNull(Long id);

    List<Event> findByHostIdAndDeletedAtIsNullOrderByStartsAtDesc(Long hostId);

    List<Event> findByHostIdAndDeletedAtIsNotNullOrderByStartsAtDesc(Long hostId);

    boolean existsByHostId(Long hostId);
}