package com.Invitation.demo.repository;

import com.Invitation.demo.entities.Envelope;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EnvelopeRepository extends JpaRepository<Envelope, Long> {

    Optional<Envelope> findByIdAndDeletedAtIsNull(Long id);

    List<Envelope> findByDeletedAtIsNullOrderByNameAsc();

    List<Envelope> findByDeletedAtIsNotNullOrderByNameAsc();
}