package com.Invitation.demo.services;

import com.Invitation.demo.entities.Envelope;
import com.Invitation.demo.entities.Event;
import com.Invitation.demo.entities.Guest;
import com.Invitation.demo.entities.Invitation;
import com.Invitation.demo.entities.Template;
import com.Invitation.demo.enums.GuestStatus;
import com.Invitation.demo.enums.InvitationStatus;
import com.Invitation.demo.enums.TemplateStatus;
import com.Invitation.demo.repository.EnvelopeRepository;
import com.Invitation.demo.repository.EventRepository;
import com.Invitation.demo.repository.GuestRepository;
import com.Invitation.demo.repository.InvitationRepository;
import com.Invitation.demo.repository.TemplateRepository;
import com.Invitation.demo.requests.InvitationRequest;
import com.Invitation.demo.responses.InvitationResponse;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class InvitationService {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final InvitationRepository invitationRepository;
    private final EventRepository eventRepository;
    private final TemplateRepository templateRepository;
    private final EnvelopeRepository envelopeRepository;
    private final GuestRepository guestRepository;

    @Transactional(readOnly = true)
    public InvitationResponse show(Long id) {
        return toResponse(findActive(id));
    }

    @Transactional(readOnly = true)
    public InvitationResponse findByEvent(Long eventId) {
        return invitationRepository.findByEventIdAndDeletedAtIsNull(eventId)
                .map(this::toResponse)
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public InvitationResponse deletedByEvent(Long eventId) {
        return invitationRepository.findByEventIdAndDeletedAtIsNotNull(eventId)
                .map(this::toResponse)
                .orElse(null);
    }

    @Transactional
    public InvitationResponse store(InvitationRequest request) {
        if (request.getEventId() == null) {
            throw new IllegalArgumentException("eventId is required");
        }
        if (request.getTemplateId() == null) {
            throw new IllegalArgumentException("templateId is required");
        }

        Event event = eventRepository.findByIdAndDeletedAtIsNull(request.getEventId())
                .orElseThrow(() -> new EntityNotFoundException("Event not found: " + request.getEventId()));

        // one invitation per event; the DB unique key on event_id also covers soft-deleted rows
        if (invitationRepository.existsByEventId(event.getId())) {
            throw new IllegalArgumentException(
                    "This event already has an invitation (restore it if it was deleted)");
        }

        Template template = templateRepository.findByIdAndDeletedAtIsNull(request.getTemplateId())
                .orElseThrow(() -> new EntityNotFoundException("Template not found: " + request.getTemplateId()));
        if (template.getStatus() != TemplateStatus.PUBLISHED) {
            throw new IllegalArgumentException("Template is not available");
        }
        // TODO: if template.isPremium(), check that the host has paid for it (Order status PAID)

        Envelope envelope = request.getEnvelopeId() != null ? findActiveEnvelope(request.getEnvelopeId()) : null;

        Invitation invitation = Invitation.builder()
                .event(event)
                .template(template)
                .envelope(envelope)
                .designJson(copy(template.getDesignJson()))   // the host edits a copy, never the template
                .publicSlug(generateSlug())
                .build();

        return toResponse(invitationRepository.save(invitation));
    }

    @Transactional
    public InvitationResponse update(Long id, InvitationRequest request) {
        Invitation invitation = findActive(id);
        if (invitation.getStatus() == InvitationStatus.SENT) {
            throw new IllegalStateException("The invitation was already sent and can no longer be edited");
        }

        if (request.getEnvelopeId() != null) {
            invitation.setEnvelope(findActiveEnvelope(request.getEnvelopeId()));
        }
        if (request.getDesignJson() != null) {
            invitation.setDesignJson(copy(request.getDesignJson()));
        }
        // null = unchanged, blank = clear the field
        if (request.getRenderedImageUrl() != null) {
            invitation.setRenderedImageUrl(
                    request.getRenderedImageUrl().isBlank() ? null : request.getRenderedImageUrl().trim());
        }

        return toResponse(invitationRepository.save(invitation));
    }

    // returns how many guests were marked as sent
    @Transactional
    public int send(Long id) {
        Invitation invitation = findActive(id);
        Event event = invitation.getEvent();

        if (event.getDeletedAt() != null) {
            throw new IllegalStateException("The event is deleted");
        }
        if (invitation.getDesignJson() == null || invitation.getDesignJson().isEmpty()) {
            throw new IllegalArgumentException("The invitation has no design yet");
        }

        boolean alreadySent = invitation.getStatus() == InvitationStatus.SENT;
        List<Guest> pending = guestRepository
                .findByEventIdAndStatusAndDeletedAtIsNullOrderByNameAsc(event.getId(), GuestStatus.PENDING);
        if (pending.isEmpty()) {
            throw new IllegalArgumentException(alreadySent
                    ? "There are no new guests to send to"
                    : "Add guests before sending");
        }

        LocalDateTime now = LocalDateTime.now();
        for (Guest guest : pending) {
            guest.setStatus(GuestStatus.SENT);
            guest.setLastEmailedAt(now);
        }
        guestRepository.saveAll(pending);

        invitation.setStatus(InvitationStatus.SENT);
        if (invitation.getSentAt() == null) invitation.setSentAt(now);
        invitationRepository.save(invitation);

        // TODO: publish an application event here (handled AFTER_COMMIT) that sends one email per
        // guest with the rendered card image and a button linking to /go/{publicSlug}?guest={inviteToken}

        return pending.size();
    }

    @Transactional
    public void regeneratePublicSlug(Long id) {
        Invitation invitation = findActive(id);
        invitation.setPublicSlug(generateSlug());
        invitationRepository.save(invitation);
    }

    @Transactional
    public void softDelete(Long id) {
        Invitation invitation = findActive(id);
        invitation.softDelete();
        invitationRepository.save(invitation);
    }

    @Transactional
    public void permanentDelete(Long id) {
        Invitation invitation = invitationRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Invitation not found: " + id));
        if (invitation.getDeletedAt() == null) {
            throw new IllegalStateException("Soft-delete the invitation first");
        }
        // detach it from the event first, otherwise the cascade on Event.invitation can re-save it
        Event event = invitation.getEvent();
        event.setInvitation(null);
        invitationRepository.delete(invitation);
    }

    @Transactional
    public void restore(Long id) {
        Invitation invitation = invitationRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Invitation not found: " + id));
        if (invitation.getDeletedAt() == null) {
            throw new IllegalStateException("Invitation is not deleted");
        }
        if (invitation.getEvent().getDeletedAt() != null) {
            throw new IllegalStateException("Restore the event first");
        }
        invitation.setDeletedAt(null);
        invitationRepository.save(invitation);
    }

    // ---------- helpers ----------

    private Invitation findActive(Long id) {
        return invitationRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new EntityNotFoundException("Invitation not found: " + id));
    }

    private Envelope findActiveEnvelope(Long id) {
        return envelopeRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new EntityNotFoundException("Envelope not found: " + id));
    }

    // 12 random bytes = 96 bits, URL-safe, 16 characters (the /go/{slug} link)
    private String generateSlug() {
        String slug;
        do {
            byte[] bytes = new byte[12];
            RANDOM.nextBytes(bytes);
            slug = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        } while (invitationRepository.existsByPublicSlug(slug));
        return slug;
    }

    // deep copy through Jackson, so no nested object is shared between template and invitation
    private Map<String, Object> copy(Map<String, Object> source) {
        if (source == null) return null;
        return MAPPER.convertValue(source, new TypeReference<Map<String, Object>>() {});
    }

    private InvitationResponse toResponse(Invitation i) {
        return InvitationResponse.builder()
                .id(i.getId())
                .eventId(i.getEvent().getId())
                .templateId(i.getTemplate() != null ? i.getTemplate().getId() : null)
                .envelopeId(i.getEnvelope() != null ? i.getEnvelope().getId() : null)
                .designJson(i.getDesignJson())
                .renderedImageUrl(i.getRenderedImageUrl())
                .publicSlug(i.getPublicSlug())
                .status(i.getStatus())
                .sentAt(i.getSentAt())
                .createdAt(i.getCreatedAt())
                .deletedAt(i.getDeletedAt())
                .build();
    }
}