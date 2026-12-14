package com.Invitation.demo.controllers;

import com.Invitation.demo.requests.EventRequest;
import com.Invitation.demo.responses.EventResponse;
import com.Invitation.demo.services.EventService;
import com.Invitation.demo.utils.HttpResponse;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;

import java.time.LocalDateTime;
import java.util.List;

@Controller
@RequiredArgsConstructor
public class EventController {

    private final EventService eventService;

    // Get a single Event record
    @QueryMapping
    public EventResponse getEvent(@Argument Long eventId) {
        return eventService.show(eventId);
    }

    // Get all Event records of a host
    @QueryMapping
    public List<EventResponse> getEventsByHost(@Argument Long hostId) {
        return eventService.findByHost(hostId);
    }

    // Get all soft-deleted Event records of a host (for restore)
    @QueryMapping
    public List<EventResponse> getDeletedEventsByHost(@Argument Long hostId) {
        return eventService.deletedByHost(hostId);
    }

    // Add an Event record
    @MutationMapping
    public HttpResponse addEvent(
            @Argument Long hostId,
            @Argument String title,
            @Argument String description,
            @Argument LocalDateTime startsAt,
            @Argument LocalDateTime endsAt,
            @Argument String timezone,
            @Argument String locationName,
            @Argument String address,
            @Argument Double lat,
            @Argument Double lng,
            @Argument String dressCode) {
        try {
            eventService.store(new EventRequest(
                    hostId, title, description, startsAt, endsAt, timezone,
                    locationName, address, lat, lng, dressCode
            ));
            return new HttpResponse(true, "Event created successfully", HttpStatus.CREATED);
        } catch (EntityNotFoundException | IllegalArgumentException e) {
            return new HttpResponse(false, "Failed to create Event: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Update an Event record (null arguments are left unchanged; blank clears an optional text field)
    @MutationMapping
    public HttpResponse updateEvent(
            @Argument Long eventId,
            @Argument String title,
            @Argument String description,
            @Argument LocalDateTime startsAt,
            @Argument LocalDateTime endsAt,
            @Argument String timezone,
            @Argument String locationName,
            @Argument String address,
            @Argument Double lat,
            @Argument Double lng,
            @Argument String dressCode) {
        try {
            eventService.update(eventId, new EventRequest(
                    null, title, description, startsAt, endsAt, timezone,
                    locationName, address, lat, lng, dressCode
            ));
            return new HttpResponse(true, "Event updated successfully", HttpStatus.OK);
        } catch (EntityNotFoundException | IllegalArgumentException e) {
            return new HttpResponse(false, "Failed to update Event: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Soft-delete an Event
    @MutationMapping
    public HttpResponse deleteEvent(@Argument Long eventId) {
        try {
            eventService.softDelete(eventId);
            return new HttpResponse(true, "Event soft-deleted successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Event not found: " + e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Permanently delete an Event record (must be soft-deleted first)
    @MutationMapping
    public HttpResponse permanentDeleteEvent(@Argument Long eventId) {
        try {
            eventService.permanentDelete(eventId);
            return new HttpResponse(true, "Event deleted successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Failed to delete Event: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (IllegalStateException e) {
            return new HttpResponse(false, "Failed to delete Event: " + e.getMessage(), HttpStatus.CONFLICT);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Restore a deleted Event
    @MutationMapping
    public HttpResponse restoreEvent(@Argument Long eventId) {
        try {
            eventService.restore(eventId);
            return new HttpResponse(true, "Event restored successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Event not found: " + e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (IllegalStateException e) {
            return new HttpResponse(false, "Failed to restore Event: " + e.getMessage(), HttpStatus.CONFLICT);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}