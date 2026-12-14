package com.Invitation.demo.services;

import com.Invitation.demo.entities.Event;
import com.Invitation.demo.entities.Invitation;
import com.Invitation.demo.entities.User;
import com.Invitation.demo.repository.EventRepository;
import com.Invitation.demo.repository.UserRepository;
import com.Invitation.demo.requests.EventRequest;
import com.Invitation.demo.responses.EventResponse;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DateTimeException;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

@Service
@RequiredArgsConstructor
public class EventService {

    private final EventRepository eventRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public EventResponse show(Long id) {
        return toResponse(findActive(id));
    }

    @Transactional(readOnly = true)
    public List<EventResponse> findByHost(Long hostId) {
        return eventRepository.findByHostIdAndDeletedAtIsNullOrderByStartsAtDesc(hostId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<EventResponse> deletedByHost(Long hostId) {
        return eventRepository.findByHostIdAndDeletedAtIsNotNullOrderByStartsAtDesc(hostId)
                .stream().map(this::toResponse).toList();
    }

    @Transactional
    public EventResponse store(EventRequest request) {
        if (request.getHostId() == null) {
            throw new IllegalArgumentException("hostId is required");
        }
        if (isBlank(request.getTitle())) {
            throw new IllegalArgumentException("Event title is required");
        }
        if (request.getStartsAt() == null) {
            throw new IllegalArgumentException("startsAt is required");
        }
        validateDates(request.getStartsAt(), request.getEndsAt());
        validateTimezone(request.getTimezone());
        validateCoordinates(request.getLat(), request.getLng());

        User host = userRepository.findById(request.getHostId())
                .orElseThrow(() -> new EntityNotFoundException("User not found: " + request.getHostId()));

        Event event = Event.builder()
                .host(host)
                .title(request.getTitle().trim())
                .description(clean(request.getDescription()))
                .startsAt(request.getStartsAt())
                .endsAt(request.getEndsAt())
                .timezone(clean(request.getTimezone()))
                .locationName(clean(request.getLocationName()))
                .address(clean(request.getAddress()))
                .lat(request.getLat())
                .lng(request.getLng())
                .dressCode(clean(request.getDressCode()))
                .build();

        return toResponse(eventRepository.save(event));
    }

    @Transactional
    public EventResponse update(Long id, EventRequest request) {
        Event event = findActive(id);

        if (request.getTitle() != null) {
            if (request.getTitle().isBlank()) {
                throw new IllegalArgumentException("Event title cannot be empty");
            }
            event.setTitle(request.getTitle().trim());
        }

        // check the dates as they will be after this update
        LocalDateTime startsAt = request.getStartsAt() != null ? request.getStartsAt() : event.getStartsAt();
        LocalDateTime endsAt = request.getEndsAt() != null ? request.getEndsAt() : event.getEndsAt();
        validateDates(startsAt, endsAt);
        event.setStartsAt(startsAt);
        event.setEndsAt(endsAt);

        if (request.getTimezone() != null) {
            validateTimezone(request.getTimezone());
            event.setTimezone(clean(request.getTimezone()));
        }

        Double lat = request.getLat() != null ? request.getLat() : event.getLat();
        Double lng = request.getLng() != null ? request.getLng() : event.getLng();
        validateCoordinates(lat, lng);
        event.setLat(lat);
        event.setLng(lng);

        // null = unchanged, blank = clear the field
        if (request.getDescription() != null) event.setDescription(clean(request.getDescription()));
        if (request.getLocationName() != null) event.setLocationName(clean(request.getLocationName()));
        if (request.getAddress() != null) event.setAddress(clean(request.getAddress()));
        if (request.getDressCode() != null) event.setDressCode(clean(request.getDressCode()));

        return toResponse(eventRepository.save(event));
    }

    @Transactional
    public void softDelete(Long id) {
        Event event = findActive(id);
        event.softDelete();
        eventRepository.save(event);
    }

    @Transactional
    public void permanentDelete(Long id) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Event not found: " + id));
        if (event.getDeletedAt() == null) {
            throw new IllegalStateException("Soft-delete the event first");
        }
        // guests (with their RSVPs), the invitation and messages are removed by cascade
        eventRepository.delete(event);
    }

    @Transactional
    public void restore(Long id) {
        Event event = eventRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Event not found: " + id));
        if (event.getDeletedAt() == null) {
            throw new IllegalStateException("Event is not deleted");
        }
        event.setDeletedAt(null);
        eventRepository.save(event);
    }

    // ---------- helpers ----------

    private Event findActive(Long id) {
        return eventRepository.findByIdAndDeletedAtIsNull(id)
                .orElseThrow(() -> new EntityNotFoundException("Event not found: " + id));
    }

    private void validateDates(LocalDateTime startsAt, LocalDateTime endsAt) {
        if (startsAt != null && endsAt != null && !endsAt.isAfter(startsAt)) {
            throw new IllegalArgumentException("endsAt must be after startsAt");
        }
    }

    private void validateTimezone(String timezone) {
        if (isBlank(timezone)) return;
        try {
            ZoneId.of(timezone.trim());
        } catch (DateTimeException e) {
            throw new IllegalArgumentException("Invalid timezone: " + timezone + " (use e.g. America/Chicago)");
        }
    }

    private void validateCoordinates(Double lat, Double lng) {
        if (lat != null && (lat < -90 || lat > 90)) {
            throw new IllegalArgumentException("lat must be between -90 and 90");
        }
        if (lng != null && (lng < -180 || lng > 180)) {
            throw new IllegalArgumentException("lng must be between -180 and 180");
        }
        if ((lat == null) != (lng == null)) {
            throw new IllegalArgumentException("Provide both lat and lng, or neither");
        }
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }

    // trims; blank becomes null
    private String clean(String s) {
        return isBlank(s) ? null : s.trim();
    }

    private EventResponse toResponse(Event e) {
        Invitation invitation = e.getInvitation();
        long guestCount = e.getGuests().stream().filter(g -> g.getDeletedAt() == null).count();

        return EventResponse.builder()
                .id(e.getId())
                .hostId(e.getHost().getId())
                .title(e.getTitle())
                .description(e.getDescription())
                .startsAt(e.getStartsAt())
                .endsAt(e.getEndsAt())
                .timezone(e.getTimezone())
                .locationName(e.getLocationName())
                .address(e.getAddress())
                .lat(e.getLat())
                .lng(e.getLng())
                .dressCode(e.getDressCode())
                .guestCount((int) guestCount)
                .invitationId(invitation != null ? invitation.getId() : null)
                .invitationSlug(invitation != null ? invitation.getPublicSlug() : null)
                .createdAt(e.getCreatedAt())
                .deletedAt(e.getDeletedAt())
                .build();
    }
}