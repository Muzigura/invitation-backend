package com.Invitation.demo.services;

import com.Invitation.demo.entities.Envelope;
import com.Invitation.demo.repository.EnvelopeRepository;
import com.Invitation.demo.repository.InvitationRepository;
import com.Invitation.demo.requests.EnvelopeRequest;
import com.Invitation.demo.responses.EnvelopeResponse;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class EnvelopeService {

    private final EnvelopeRepository envelopeRepository;
    private final InvitationRepository invitationRepository;

    @Transactional(readOnly = true)
    public EnvelopeResponse show(Long id) {
        return toResponse(findActive(id));
    }

    @Transactional(readOnly = true)
    public List<EnvelopeResponse> index() {
        return envelopeRepository.findByDeletedAtIsNullOrderByNameAsc()
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<EnvelopeResponse> deleted() {
        return envelopeRepository.findByDeletedAtIsNotNullOrderByNameAsc()
                .stream().map(this::toResponse).toList();
    }

    @Transactional
    public EnvelopeResponse store(EnvelopeRequest request) {
        if (isBlank(request.getName())) {
            throw new IllegalArgumentException("Envelope name is required");
        }

        Envelope envelope = Envelope.builder()
                .name(request.getName().trim())
                .outerColor(clean(request.getOuterColor()))
                .linerImageUrl(clean(request.getLinerImageUrl()))
                .previewUrl(clean(request.getPreviewUrl()))
                .build();

        return toResponse(envelopeRepository.save(envelope));
    }

    @Transactional
    public EnvelopeResponse update(Long id, EnvelopeRequest request) {
        Envelope envelope = findActive(id);

        if (request.getName() != null) {
            if (request.getName().isBlank()) {
                throw new IllegalArgumentException("Envelope name cannot be empty");
            }
            envelope.setName(request.getName().trim());
        }
        // null = unchanged, blank = clear the field
        if (request.getOuterColor() != null) envelope.setOuterColor(clean(request.getOuterColor()));
        if (request.getLinerImageUrl() != null) envelope.setLinerImageUrl(clean(request.getLinerImageUrl()));
        if (request.getPreviewUrl() != null) envelope.setPreviewUrl(clean(request.getPreviewUrl()));

        return toResponse(envelopeRepository.save(envelope));
    }

    @Transactional
    public void softDelete(Long id) {
        Envelope envelope = findActive(id);
        envelope.softDelete();
        envelopeRepository.save(envelope);
    }

    @Transactional
    public void permanentDelete(Long id) {
        Envelope envelope = envelopeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Envelope not found: " + id));
        if (invitationRepository.existsByEnvelopeId(id)) {
            throw new IllegalStateException("Envelope is used by existing invitations");
        }
        envelopeRepository.delete(envelope);
    }

    @Transactional
    public void restore(Long id) {
        Envelope envelope = envelopeRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Envelope not found: " + id));
        if (envelope.getDeletedAt() == null) {
            throw new IllegalStateException("Envelope is not deleted");
        }
        envelope.setDeletedAt(null);
        envelopeRepository.save(envelope);
    }

    // ---------- helpers ----------

    private Envelope findActive(Long id) {
        return envelopeRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new EntityNotFoundException("Envelope not found: " + id));
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    // trims; blank becomes null
    private String clean(String s) {
        return isBlank(s) ? null : s.trim();
    }

    private EnvelopeResponse toResponse(Envelope e) {
        return EnvelopeResponse.builder()
                .id(e.getId())
                .name(e.getName())
                .outerColor(e.getOuterColor())
                .linerImageUrl(e.getLinerImageUrl())
                .previewUrl(e.getPreviewUrl())
                .createdAt(e.getCreatedAt())
                .deletedAt(e.getDeletedAt())
                .build();
    }
}