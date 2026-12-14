package com.Invitation.demo.services;

import com.Invitation.demo.entities.Event;
import com.Invitation.demo.entities.Guest;
import com.Invitation.demo.entities.Rsvp;
import com.Invitation.demo.enums.GuestStatus;
import com.Invitation.demo.enums.InvitationStatus;
import com.Invitation.demo.enums.RsvpResponse;
import com.Invitation.demo.repository.EventRepository;
import com.Invitation.demo.repository.GuestRepository;
import com.Invitation.demo.repository.InvitationRepository;
import com.Invitation.demo.repository.RsvpRepository;
import com.Invitation.demo.requests.RsvpRequest;
import com.Invitation.demo.responses.RsvpDetailResponse;
import com.Invitation.demo.responses.RsvpSummaryResponse;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RsvpService {

    private static final int MAX_NOTE_LENGTH = 1000;

    private final RsvpRepository rsvpRepository;
    private final GuestRepository guestRepository;
    private final InvitationRepository invitationRepository;
    private final EventRepository eventRepository;

    @Transactional(readOnly = true)
    public RsvpDetailResponse show(Long id) {
        return toResponse(findActive(id));
    }

    @Transactional(readOnly = true)
    public List<RsvpDetailResponse> findByEvent(Long eventId, RsvpResponse response) {
        return activeRsvps(eventId).stream()
                .filter(r -> response == null || r.getResponse() == response)
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public RsvpSummaryResponse summary(Long eventId) {
        eventRepository.findByIdAndDeletedAtIsNull(eventId)
                .orElseThrow(() -> new EntityNotFoundException("Event not found: " + eventId));

        List<Rsvp> rsvps = activeRsvps(eventId);
        long invited = guestRepository.countByEventIdAndDeletedAtIsNull(eventId);

        long yes = rsvps.stream().filter(r -> r.getResponse() == RsvpResponse.YES).count();
        long no = rsvps.stream().filter(r -> r.getResponse() == RsvpResponse.NO).count();
        long maybe = rsvps.stream().filter(r -> r.getResponse() == RsvpResponse.MAYBE).count();
        int yesHeadcount = rsvps.stream().filter(r -> r.getResponse() == RsvpResponse.YES)
                .mapToInt(Rsvp::getPartySize).sum();
        int maybeHeadcount = rsvps.stream().filter(r -> r.getResponse() == RsvpResponse.MAYBE)
                .mapToInt(Rsvp::getPartySize).sum();

        return RsvpSummaryResponse.builder()
                .eventId(eventId)
                .invited((int) invited)
                .responded(rsvps.size())
                .pending((int) Math.max(0, invited - rsvps.size()))
                .yes((int) yes)
                .no((int) no)
                .maybe((int) maybe)
                .attendingHeadcount(yesHeadcount)
                .maybeHeadcount(maybeHeadcount)
                .build();
    }

    // the guest only sees their own answer; null when they have not answered yet
    @Transactional(readOnly = true)
    public RsvpDetailResponse findByInviteToken(String inviteToken) {
        Guest guest = findActiveGuest(inviteToken);
        return rsvpRepository.findByGuestIdAndDeletedAtIsNull(guest.getId())
                .map(this::toResponse)
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public List<RsvpDetailResponse> deletedByEvent(Long eventId) {
        return rsvpRepository.findByGuestEventIdAndDeletedAtIsNotNullOrderByRespondedAtDesc(eventId)
                .stream().map(this::toResponse).toList();
    }

    // creates the answer, or replaces it if the guest answers again
    @Transactional
    public RsvpDetailResponse submit(RsvpRequest request) {
        if (request.getInviteToken() == null || request.getInviteToken().isBlank()) {
            throw new IllegalArgumentException("inviteToken is required");
        }
        if (request.getResponse() == null) {
            throw new IllegalArgumentException("response is required (YES, NO or MAYBE)");
        }

        Guest guest = findActiveGuest(request.getInviteToken());
        assertOpenForRsvp(guest.getEvent());

        int partySize = resolvePartySize(request.getResponse(), request.getPartySize(), guest.getPlusOnesAllowed());
        String note = cleanNote(request.getNote());

        // reuse the row (even a soft-deleted one), because rsvps.guest_id is unique
        Rsvp rsvp = rsvpRepository.findByGuestId(guest.getId())
                .orElseGet(() -> Rsvp.builder().guest(guest).build());
        rsvp.setResponse(request.getResponse());
        rsvp.setPartySize(partySize);
        rsvp.setNote(note);
        rsvp.setRespondedAt(LocalDateTime.now());
        rsvp.setDeletedAt(null);

        guest.setRsvp(rsvp);
        guest.setStatus(GuestStatus.RESPONDED);

        Rsvp saved = rsvpRepository.save(rsvp);
        guestRepository.save(guest);

        // TODO: notify the host about the new answer, after commit

        return toResponse(saved);
    }

    @Transactional
    public void trackOpened(String inviteToken) {
        Guest guest = findActiveGuest(inviteToken);
        if (guest.getOpenedAt() == null) {
            guest.setOpenedAt(LocalDateTime.now());
        }
        if (guest.getStatus() == GuestStatus.SENT) {
            guest.setStatus(GuestStatus.OPENED);
        }
        guestRepository.save(guest);
    }

    // host correction: allowed even after the event started
    @Transactional
    public RsvpDetailResponse update(Long id, RsvpRequest request) {
        Rsvp rsvp = findActive(id);
        Guest guest = rsvp.getGuest();

        RsvpResponse response = request.getResponse() != null ? request.getResponse() : rsvp.getResponse();
        Integer requested = request.getPartySize() != null
                ? request.getPartySize()
                : (response != RsvpResponse.NO && rsvp.getPartySize() > 0 ? rsvp.getPartySize() : null);

        rsvp.setResponse(response);
        rsvp.setPartySize(resolvePartySize(response, requested, guest.getPlusOnesAllowed()));
        // null = unchanged, blank = clear the note
        if (request.getNote() != null) rsvp.setNote(cleanNote(request.getNote()));

        return toResponse(rsvpRepository.save(rsvp));
    }

    @Transactional
    public void softDelete(Long id) {
        Rsvp rsvp = findActive(id);
        rsvp.softDelete();
        rsvpRepository.save(rsvp);

        Guest guest = rsvp.getGuest();
        guest.setStatus(guest.getOpenedAt() != null ? GuestStatus.OPENED : GuestStatus.SENT);
        guestRepository.save(guest);
    }

    @Transactional
    public void permanentDelete(Long id) {
        Rsvp rsvp = rsvpRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("RSVP not found: " + id));
        if (rsvp.getDeletedAt() == null) {
            throw new IllegalStateException("Soft-delete the RSVP first");
        }
        // detach it from the guest first, otherwise the cascade on Guest.rsvp can re-save it
        Guest guest = rsvp.getGuest();
        guest.setRsvp(null);
        rsvpRepository.delete(rsvp);
    }

    @Transactional
    public void restore(Long id) {
        Rsvp rsvp = rsvpRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("RSVP not found: " + id));
        if (rsvp.getDeletedAt() == null) {
            throw new IllegalStateException("RSVP is not deleted");
        }
        Guest guest = rsvp.getGuest();
        if (guest.getDeletedAt() != null) {
            throw new IllegalStateException("Restore the guest first");
        }
        rsvp.setDeletedAt(null);
        rsvpRepository.save(rsvp);

        guest.setStatus(GuestStatus.RESPONDED);
        guestRepository.save(guest);
    }

    // ---------- helpers ----------

    private Rsvp findActive(Long id) {
        return rsvpRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new EntityNotFoundException("RSVP not found: " + id));
    }

    // RSVPs of the event that are not deleted, and whose guest is not deleted either
    private List<Rsvp> activeRsvps(Long eventId) {
        return rsvpRepository.findByGuestEventIdAndDeletedAtIsNullOrderByRespondedAtDesc(eventId).stream()
                .filter(r -> r.getGuest().getDeletedAt() == null)
                .toList();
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

    private void assertOpenForRsvp(Event event) {
        boolean sent = invitationRepository.findByEventIdAndDeletedAtIsNull(event.getId())
                .map(i -> i.getStatus() == InvitationStatus.SENT)
                .orElse(false);
        if (!sent) {
            throw new IllegalStateException("RSVPs are not open yet");
        }
        // event times are stored in UTC
        if (!event.getStartsAt().isAfter(LocalDateTime.now(ZoneOffset.UTC))) {
            throw new IllegalStateException("RSVPs are closed because the event has already started");
        }
    }

    // NO = nobody comes (0); YES and MAYBE = 1 up to the guest plus their allowed plus-ones
    private int resolvePartySize(RsvpResponse response, Integer requested, int plusOnesAllowed) {
        if (response == RsvpResponse.NO) return 0;
        int size = requested != null ? requested : 1;
        int max = 1 + plusOnesAllowed;
        if (size < 1 || size > max) {
            throw new IllegalArgumentException("Party size must be between 1 and " + max);
        }
        return size;
    }

    // trims; blank becomes null
    private String cleanNote(String note) {
        if (note == null || note.isBlank()) return null;
        String trimmed = note.trim();
        if (trimmed.length() > MAX_NOTE_LENGTH) {
            throw new IllegalArgumentException("Note is too long (max " + MAX_NOTE_LENGTH + " characters)");
        }
        return trimmed;
    }

    private RsvpDetailResponse toResponse(Rsvp r) {
        Guest g = r.getGuest();

        return RsvpDetailResponse.builder()
                .id(r.getId())
                .guestId(g.getId())
                .guestName(g.getName())
                .eventId(g.getEvent().getId())
                .response(r.getResponse())
                .partySize(r.getPartySize())
                .note(r.getNote())
                .respondedAt(r.getRespondedAt())
                .createdAt(r.getCreatedAt())
                .deletedAt(r.getDeletedAt())
                .build();
    }
}