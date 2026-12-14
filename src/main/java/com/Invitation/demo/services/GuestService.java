package com.Invitation.demo.services;

import com.Invitation.demo.entities.Contact;
import com.Invitation.demo.entities.Event;
import com.Invitation.demo.entities.Guest;
import com.Invitation.demo.entities.Rsvp;
import com.Invitation.demo.enums.GuestStatus;
import com.Invitation.demo.repository.ContactRepository;
import com.Invitation.demo.repository.EventRepository;
import com.Invitation.demo.repository.GuestRepository;
import com.Invitation.demo.requests.GuestRequest;
import com.Invitation.demo.responses.GuestResponse;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class GuestService {

    private static final int MAX_PLUS_ONES = 10;
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    private static final Pattern PHONE = Pattern.compile("^[+0-9 ()-]{6,20}$");

    private final GuestRepository guestRepository;
    private final EventRepository eventRepository;
    private final ContactRepository contactRepository;

    public record ImportResult(int added, int skipped) {}

    @Transactional(readOnly = true)
    public GuestResponse show(Long id) {
        return toResponse(findActive(id));
    }

    @Transactional(readOnly = true)
    public List<GuestResponse> findByEvent(Long eventId, GuestStatus status) {
        List<Guest> guests = status == null
                ? guestRepository.findByEventIdAndDeletedAtIsNullOrderByNameAsc(eventId)
                : guestRepository.findByEventIdAndStatusAndDeletedAtIsNullOrderByNameAsc(eventId, status);
        return guests.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<GuestResponse> deletedByEvent(Long eventId) {
        return guestRepository.findByEventIdAndDeletedAtIsNotNullOrderByNameAsc(eventId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional
    public GuestResponse store(GuestRequest request) {
        if (request.getEventId() == null) {
            throw new IllegalArgumentException("eventId is required");
        }
        if (isBlank(request.getName())) {
            throw new IllegalArgumentException("Guest name is required");
        }
        String email = isBlank(request.getEmail()) ? null : normalizeEmail(request.getEmail());
        String phone = isBlank(request.getPhone()) ? null : normalizePhone(request.getPhone());
        if (email == null && phone == null) {
            throw new IllegalArgumentException("Provide an email or a phone number");
        }
        int plusOnes = validatePlusOnes(request.getPlusOnesAllowed() != null ? request.getPlusOnesAllowed() : 0);

        Event event = findActiveEvent(request.getEventId());

        // the DB unique key (event_id, email) also covers soft-deleted rows
        if (email != null && guestRepository.existsByEventIdAndEmail(event.getId(), email)) {
            throw new IllegalArgumentException(
                    "A guest with this email already exists (it may be in the deleted list; restore it instead)");
        }

        Guest guest = Guest.builder()
                .event(event)
                .name(request.getName().trim())
                .email(email)
                .phone(phone)
                .inviteToken(generateToken())
                .plusOnesAllowed(plusOnes)
                .build();

        return toResponse(guestRepository.save(guest));
    }

    @Transactional
    public ImportResult storeFromContacts(Long eventId, List<Long> contactIds, Integer plusOnesAllowed) {
        if (contactIds == null || contactIds.isEmpty()) {
            throw new IllegalArgumentException("contactIds is required");
        }
        int plusOnes = validatePlusOnes(plusOnesAllowed != null ? plusOnesAllowed : 0);
        Event event = findActiveEvent(eventId);

        int added = 0;
        int skipped = 0;
        for (Long contactId : contactIds) {
            Contact contact = contactRepository.findByIdAndDeletedAtIsNull(contactId)
                    .orElseThrow(() -> new EntityNotFoundException("Contact not found: " + contactId));
            if (!contact.getOwner().getId().equals(event.getHost().getId())) {
                throw new IllegalArgumentException("Contact " + contactId + " does not belong to the event host");
            }
            if (guestRepository.existsByEventIdAndEmail(event.getId(), contact.getEmail())) {
                skipped++;
                continue;
            }
            guestRepository.save(Guest.builder()
                    .event(event)
                    .name(contact.getName())
                    .email(contact.getEmail())
                    .inviteToken(generateToken())
                    .plusOnesAllowed(plusOnes)
                    .build());
            added++;
        }
        return new ImportResult(added, skipped);
    }

    @Transactional
    public GuestResponse update(Long id, GuestRequest request) {
        Guest guest = findActive(id);

        if (request.getName() != null) {
            if (request.getName().isBlank()) {
                throw new IllegalArgumentException("Guest name cannot be empty");
            }
            guest.setName(request.getName().trim());
        }

        // null = unchanged, blank = clear the field
        String email = guest.getEmail();
        String phone = guest.getPhone();
        if (request.getEmail() != null) {
            email = isBlank(request.getEmail()) ? null : normalizeEmail(request.getEmail());
            if (email != null && guestRepository.existsByEventIdAndEmailAndIdNot(
                    guest.getEvent().getId(), email, id)) {
                throw new IllegalArgumentException("A guest with this email already exists");
            }
        }
        if (request.getPhone() != null) {
            phone = isBlank(request.getPhone()) ? null : normalizePhone(request.getPhone());
        }
        if (email == null && phone == null) {
            throw new IllegalArgumentException("A guest needs an email or a phone number");
        }
        guest.setEmail(email);
        guest.setPhone(phone);

        if (request.getPlusOnesAllowed() != null) {
            int plusOnes = validatePlusOnes(request.getPlusOnesAllowed());
            Rsvp rsvp = guest.getRsvp();
            if (rsvp != null && rsvp.getPartySize() > 1 + plusOnes) {
                throw new IllegalArgumentException(
                        "Guest already RSVP'd for " + rsvp.getPartySize() + " people");
            }
            guest.setPlusOnesAllowed(plusOnes);
        }

        return toResponse(guestRepository.save(guest));
    }

    @Transactional
    public void regenerateInviteToken(Long id) {
        Guest guest = findActive(id);
        guest.setInviteToken(generateToken());
        guestRepository.save(guest);
    }

    @Transactional
    public void softDelete(Long id) {
        Guest guest = findActive(id);
        guest.softDelete();
        guestRepository.save(guest);
    }

    @Transactional
    public void permanentDelete(Long id) {
        Guest guest = guestRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Guest not found: " + id));
        // the guest's RSVP is removed by cascade
        guestRepository.delete(guest);
    }

    @Transactional
    public void restore(Long id) {
        Guest guest = guestRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Guest not found: " + id));
        if (guest.getDeletedAt() == null) {
            throw new IllegalStateException("Guest is not deleted");
        }
        if (guest.getEvent().getDeletedAt() != null) {
            throw new IllegalStateException("Restore the event first");
        }
        guest.setDeletedAt(null);
        guestRepository.save(guest);
    }

    // ---------- helpers ----------

    private Guest findActive(Long id) {
        return guestRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new EntityNotFoundException("Guest not found: " + id));
    }

    private Event findActiveEvent(Long eventId) {
        return eventRepository.findByIdAndDeletedAtIsNull(eventId)
                .orElseThrow(() -> new EntityNotFoundException("Event not found: " + eventId));
    }

    // 16 random bytes = 128 bits, URL-safe, 22 characters
    private String generateToken() {
        String token;
        do {
            byte[] bytes = new byte[16];
            RANDOM.nextBytes(bytes);
            token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        } while (guestRepository.existsByInviteToken(token));
        return token;
    }

    private int validatePlusOnes(int plusOnes) {
        if (plusOnes < 0 || plusOnes > MAX_PLUS_ONES) {
            throw new IllegalArgumentException("plusOnesAllowed must be between 0 and " + MAX_PLUS_ONES);
        }
        return plusOnes;
    }

    private String normalizeEmail(String email) {
        String e = email.trim().toLowerCase(Locale.ROOT);
        if (!EMAIL.matcher(e).matches()) {
            throw new IllegalArgumentException("Invalid email address: " + email);
        }
        return e;
    }

    private String normalizePhone(String phone) {
        String p = phone.trim();
        if (!PHONE.matcher(p).matches()) {
            throw new IllegalArgumentException("Invalid phone number: " + phone);
        }
        return p;
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    private GuestResponse toResponse(Guest g) {
        Rsvp rsvp = g.getRsvp();

        return GuestResponse.builder()
                .id(g.getId())
                .eventId(g.getEvent().getId())
                .name(g.getName())
                .email(g.getEmail())
                .phone(g.getPhone())
                .inviteToken(g.getInviteToken())
                .plusOnesAllowed(g.getPlusOnesAllowed())
                .status(g.getStatus())
                .lastEmailedAt(g.getLastEmailedAt())
                .openedAt(g.getOpenedAt())
                .rsvpResponse(rsvp != null ? rsvp.getResponse() : null)
                .rsvpPartySize(rsvp != null ? rsvp.getPartySize() : null)
                .rsvpNote(rsvp != null ? rsvp.getNote() : null)
                .respondedAt(rsvp != null ? rsvp.getRespondedAt() : null)
                .createdAt(g.getCreatedAt())
                .deletedAt(g.getDeletedAt())
                .build();
    }
}