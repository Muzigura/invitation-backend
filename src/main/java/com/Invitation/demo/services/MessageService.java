package com.Invitation.demo.services;

import com.Invitation.demo.entities.Event;
import com.Invitation.demo.entities.Guest;
import com.Invitation.demo.entities.Message;
import com.Invitation.demo.enums.AuthorType;
import com.Invitation.demo.repository.EventRepository;
import com.Invitation.demo.repository.GuestRepository;
import com.Invitation.demo.repository.MessageRepository;
import com.Invitation.demo.requests.MessageRequest;
import com.Invitation.demo.responses.MessageResponse;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class MessageService {

    private static final int MAX_BODY_LENGTH = 2000;
    private static final int MAX_GUEST_MESSAGES_PER_HOUR = 10;

    private final MessageRepository messageRepository;
    private final EventRepository eventRepository;
    private final GuestRepository guestRepository;

    @Transactional(readOnly = true)
    public MessageResponse show(Long id) {
        return toResponse(findActive(id));
    }

    @Transactional(readOnly = true)
    public List<MessageResponse> findByEvent(Long eventId) {
        return messageRepository.findByEventIdAndDeletedAtIsNullOrderByCreatedAtAsc(eventId)
                .stream().map(this::toResponse).toList();
    }

    // the guest only sees the thread of the event they were invited to
    @Transactional(readOnly = true)
    public List<MessageResponse> findByInviteToken(String inviteToken) {
        Guest guest = findActiveGuest(inviteToken);
        return messageRepository.findByEventIdAndDeletedAtIsNullOrderByCreatedAtAsc(guest.getEvent().getId())
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<MessageResponse> deletedByEvent(Long eventId) {
        return messageRepository.findByEventIdAndDeletedAtIsNotNullOrderByCreatedAtAsc(eventId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional
    public MessageResponse storeFromHost(MessageRequest request) {
        if (request.getEventId() == null) {
            throw new IllegalArgumentException("eventId is required");
        }
        String body = validateBody(request.getBody());

        Event event = eventRepository.findByIdAndDeletedAtIsNull(request.getEventId())
                .orElseThrow(() -> new EntityNotFoundException("Event not found: " + request.getEventId()));

        Message message = Message.builder()
                .event(event)
                .authorType(AuthorType.HOST)
                .body(body)
                .build();

        // TODO: notify guests (email / push) about the host update, after commit

        return toResponse(messageRepository.save(message));
    }

    @Transactional
    public MessageResponse storeFromGuest(MessageRequest request) {
        if (request.getInviteToken() == null || request.getInviteToken().isBlank()) {
            throw new IllegalArgumentException("inviteToken is required");
        }
        String body = validateBody(request.getBody());
        Guest guest = findActiveGuest(request.getInviteToken());

        // simple spam limit; add real rate limiting (Bucket4j) in front of the public endpoints too
        long recent = messageRepository.countByGuestIdAndCreatedAtAfter(
                guest.getId(), LocalDateTime.now().minusHours(1));
        if (recent >= MAX_GUEST_MESSAGES_PER_HOUR) {
            throw new IllegalStateException("Too many messages, please try again later");
        }

        Message message = Message.builder()
                .event(guest.getEvent())
                .authorType(AuthorType.GUEST)
                .guest(guest)
                .body(body)
                .build();

        // TODO: notify the host about the new guest comment, after commit

        return toResponse(messageRepository.save(message));
    }

    @Transactional
    public MessageResponse update(Long id, MessageRequest request) {
        Message message = findActive(id);
        message.setBody(validateBody(request.getBody()));
        return toResponse(messageRepository.save(message));
    }

    @Transactional
    public void softDelete(Long id) {
        Message message = findActive(id);
        message.softDelete();
        messageRepository.save(message);
    }

    @Transactional
    public void permanentDelete(Long id) {
        Message message = messageRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Message not found: " + id));
        messageRepository.delete(message);
    }

    @Transactional
    public void restore(Long id) {
        Message message = messageRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Message not found: " + id));
        if (message.getDeletedAt() == null) {
            throw new IllegalStateException("Message is not deleted");
        }
        if (message.getEvent().getDeletedAt() != null) {
            throw new IllegalStateException("Restore the event first");
        }
        message.setDeletedAt(null);
        messageRepository.save(message);
    }

    // ---------- helpers ----------

    private Message findActive(Long id) {
        return messageRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new EntityNotFoundException("Message not found: " + id));
    }

    // same message for an unknown, removed or deleted-event token, so tokens can't be probed
    private Guest findActiveGuest(String inviteToken) {
        Guest guest = guestRepository.findByInviteToken(inviteToken)
                .orElseThrow(() -> new EntityNotFoundException("Invalid invite link"));
        if (guest.getDeletedAt() != null || guest.getEvent().getDeletedAt() != null) {
            throw new EntityNotFoundException("Invalid invite link");
        }
        return guest;
    }

    private String validateBody(String body) {
        if (body == null || body.isBlank()) {
            throw new IllegalArgumentException("Message body is required");
        }
        String trimmed = body.trim();
        if (trimmed.length() > MAX_BODY_LENGTH) {
            throw new IllegalArgumentException("Message is too long (max " + MAX_BODY_LENGTH + " characters)");
        }
        return trimmed;
    }

    private MessageResponse toResponse(Message m) {
        Guest guest = m.getGuest();

        return MessageResponse.builder()
                .id(m.getId())
                .eventId(m.getEvent().getId())
                .authorType(m.getAuthorType())
                .guestId(guest != null ? guest.getId() : null)
                .guestName(guest != null ? guest.getName() : null)
                .body(m.getBody())
                .createdAt(m.getCreatedAt())
                .deletedAt(m.getDeletedAt())
                .build();
    }
}