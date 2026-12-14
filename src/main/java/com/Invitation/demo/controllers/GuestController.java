package com.Invitation.demo.controllers;

import com.Invitation.demo.enums.GuestStatus;
import com.Invitation.demo.requests.GuestRequest;
import com.Invitation.demo.responses.GuestResponse;
import com.Invitation.demo.services.GuestService;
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
public class GuestController {

    private final GuestService guestService;

    // Get a single Guest record
    @QueryMapping
    public GuestResponse getGuest(@Argument Long guestId) {
        return guestService.show(guestId);
    }

    // Get all Guest records of an event (optionally filtered by status)
    @QueryMapping
    public List<GuestResponse> getGuestsByEvent(@Argument Long eventId, @Argument GuestStatus status) {
        return guestService.findByEvent(eventId, status);
    }

    // Get all soft-deleted Guest records of an event (for restore)
    @QueryMapping
    public List<GuestResponse> getDeletedGuestsByEvent(@Argument Long eventId) {
        return guestService.deletedByEvent(eventId);
    }

    // Add a Guest record
    @MutationMapping
    public HttpResponse addGuest(
            @Argument Long eventId,
            @Argument String name,
            @Argument String email,
            @Argument String phone,
            @Argument Integer plusOnesAllowed) {
        try {
            guestService.store(new GuestRequest(
                    eventId, name, email, phone, plusOnesAllowed
            ));
            return new HttpResponse(true, "Guest created successfully", HttpStatus.CREATED);
        } catch (EntityNotFoundException | IllegalArgumentException e) {
            return new HttpResponse(false, "Failed to create Guest: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Add many Guests at once from the host's contacts (existing emails are skipped)
    @MutationMapping
    public HttpResponse addGuestsFromContacts(
            @Argument Long eventId,
            @Argument List<Long> contactIds,
            @Argument Integer plusOnesAllowed) {
        try {
            GuestService.ImportResult result = guestService.storeFromContacts(eventId, contactIds, plusOnesAllowed);
            return new HttpResponse(true,
                    "Added " + result.added() + " guest(s), skipped " + result.skipped() + " already on the list",
                    HttpStatus.CREATED);
        } catch (EntityNotFoundException | IllegalArgumentException e) {
            return new HttpResponse(false, "Failed to add guests: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Update a Guest record (null arguments are left unchanged; blank clears email or phone)
    @MutationMapping
    public HttpResponse updateGuest(
            @Argument Long guestId,
            @Argument String name,
            @Argument String email,
            @Argument String phone,
            @Argument Integer plusOnesAllowed) {
        try {
            guestService.update(guestId, new GuestRequest(
                    null, name, email, phone, plusOnesAllowed
            ));
            return new HttpResponse(true, "Guest updated successfully", HttpStatus.OK);
        } catch (EntityNotFoundException | IllegalArgumentException e) {
            return new HttpResponse(false, "Failed to update Guest: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Create a new invite link for a Guest (the old link stops working)
    @MutationMapping
    public HttpResponse regenerateGuestInviteToken(@Argument Long guestId) {
        try {
            guestService.regenerateInviteToken(guestId);
            return new HttpResponse(true, "Invite link regenerated successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Guest not found: " + e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Soft-delete a Guest
    @MutationMapping
    public HttpResponse deleteGuest(@Argument Long guestId) {
        try {
            guestService.softDelete(guestId);
            return new HttpResponse(true, "Guest soft-deleted successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Guest not found: " + e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Permanently delete a Guest record (also removes the guest's RSVP)
    @MutationMapping
    public HttpResponse permanentDeleteGuest(@Argument Long guestId) {
        try {
            guestService.permanentDelete(guestId);
            return new HttpResponse(true, "Guest deleted successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Failed to delete Guest: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Restore a deleted Guest
    @MutationMapping
    public HttpResponse restoreGuest(@Argument Long guestId) {
        try {
            guestService.restore(guestId);
            return new HttpResponse(true, "Guest restored successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Guest not found: " + e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (IllegalStateException e) {
            return new HttpResponse(false, "Failed to restore Guest: " + e.getMessage(), HttpStatus.CONFLICT);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}