package com.Invitation.demo.controllers;

import com.Invitation.demo.enums.RsvpResponse;
import com.Invitation.demo.requests.RsvpRequest;
import com.Invitation.demo.responses.RsvpDetailResponse;
import com.Invitation.demo.responses.RsvpSummaryResponse;
import com.Invitation.demo.services.RsvpService;
import com.Invitation.demo.utils.HttpResponse;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;

import java.util.List;

@Controller
@RequiredArgsConstructor
public class RsvpController {

    private final RsvpService rsvpService;

    // Get a single Rsvp record (host view)
    @QueryMapping
    public RsvpDetailResponse getRsvp(@Argument Long rsvpId) {
        return rsvpService.show(rsvpId);
    }

    // Get all Rsvp records of an event (optionally filtered by YES / NO / MAYBE)
    @QueryMapping
    public List<RsvpDetailResponse> getRsvpsByEvent(@Argument Long eventId, @Argument RsvpResponse response) {
        return rsvpService.findByEvent(eventId, response);
    }

    // Get the headcount summary of an event (yes / no / maybe / pending)
    @QueryMapping
    public RsvpSummaryResponse getRsvpSummary(@Argument Long eventId) {
        return rsvpService.summary(eventId);
    }

    // Get the guest's own Rsvp using the invite token (guest view, no login)
    @QueryMapping
    public RsvpDetailResponse getRsvpByInviteToken(@Argument String inviteToken) {
        return rsvpService.findByInviteToken(inviteToken);
    }

    // Get all soft-deleted Rsvp records of an event (for restore)
    @QueryMapping
    public List<RsvpDetailResponse> getDeletedRsvpsByEvent(@Argument Long eventId) {
        return rsvpService.deletedByEvent(eventId);
    }

    // Add or replace a guest's Rsvp using the invite token (guest view, no login)
    @MutationMapping
    public HttpResponse submitRsvp(
            @Argument String inviteToken,
            @Argument RsvpResponse response,
            @Argument Integer partySize,
            @Argument String note) {
        try {
            rsvpService.submit(new RsvpRequest(
                    inviteToken, response, partySize, note
            ));
            return new HttpResponse(true, "RSVP saved successfully", HttpStatus.CREATED);
        } catch (EntityNotFoundException | IllegalArgumentException e) {
            return new HttpResponse(false, "Failed to save RSVP: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (IllegalStateException e) {
            return new HttpResponse(false, "Failed to save RSVP: " + e.getMessage(), HttpStatus.CONFLICT);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Record that the guest opened the invitation page (guest view, no login)
    @MutationMapping
    public HttpResponse trackInvitationOpened(@Argument String inviteToken) {
        try {
            rsvpService.trackOpened(inviteToken);
            return new HttpResponse(true, "Invitation open recorded", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Invalid invite link", HttpStatus.NOT_FOUND);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Update an Rsvp record as the host (null arguments are left unchanged)
    @MutationMapping
    public HttpResponse updateRsvp(
            @Argument Long rsvpId,
            @Argument RsvpResponse response,
            @Argument Integer partySize,
            @Argument String note) {
        try {
            rsvpService.update(rsvpId, new RsvpRequest(
                    null, response, partySize, note
            ));
            return new HttpResponse(true, "RSVP updated successfully", HttpStatus.OK);
        } catch (EntityNotFoundException | IllegalArgumentException e) {
            return new HttpResponse(false, "Failed to update RSVP: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Soft-delete an Rsvp (the guest goes back to "not responded")
    @MutationMapping
    public HttpResponse deleteRsvp(@Argument Long rsvpId) {
        try {
            rsvpService.softDelete(rsvpId);
            return new HttpResponse(true, "RSVP soft-deleted successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "RSVP not found: " + e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Permanently delete an Rsvp record (must be soft-deleted first)
    @MutationMapping
    public HttpResponse permanentDeleteRsvp(@Argument Long rsvpId) {
        try {
            rsvpService.permanentDelete(rsvpId);
            return new HttpResponse(true, "RSVP deleted successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Failed to delete RSVP: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (IllegalStateException e) {
            return new HttpResponse(false, "Failed to delete RSVP: " + e.getMessage(), HttpStatus.CONFLICT);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Restore a deleted Rsvp
    @MutationMapping
    public HttpResponse restoreRsvp(@Argument Long rsvpId) {
        try {
            rsvpService.restore(rsvpId);
            return new HttpResponse(true, "RSVP restored successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "RSVP not found: " + e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (IllegalStateException e) {
            return new HttpResponse(false, "Failed to restore RSVP: " + e.getMessage(), HttpStatus.CONFLICT);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}