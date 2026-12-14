package com.Invitation.demo.controllers;

import com.Invitation.demo.requests.InvitationRequest;
import com.Invitation.demo.responses.InvitationResponse;
import com.Invitation.demo.services.InvitationService;
import com.Invitation.demo.utils.HttpResponse;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;

import java.util.Map;

@Controller
@RequiredArgsConstructor
public class InvitationController {

    private final InvitationService invitationService;

    // Get a single Invitation record (host view, drafts included)
    @QueryMapping
    public InvitationResponse getInvitation(@Argument Long invitationId) {
        return invitationService.show(invitationId);
    }

    // Get the Invitation of an event
    @QueryMapping
    public InvitationResponse getInvitationByEvent(@Argument Long eventId) {
        return invitationService.findByEvent(eventId);
    }

    // Get the soft-deleted Invitation of an event (for restore)
    @QueryMapping
    public InvitationResponse getDeletedInvitationByEvent(@Argument Long eventId) {
        return invitationService.deletedByEvent(eventId);
    }

    // Add an Invitation record (copies the template design)
    @MutationMapping
    public HttpResponse addInvitation(
            @Argument Long eventId,
            @Argument Long templateId,
            @Argument Long envelopeId) {
        try {
            invitationService.store(new InvitationRequest(
                    eventId, templateId, envelopeId, null, null
            ));
            return new HttpResponse(true, "Invitation created successfully", HttpStatus.CREATED);
        } catch (EntityNotFoundException | IllegalArgumentException e) {
            return new HttpResponse(false, "Failed to create Invitation: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Update an Invitation record (null arguments are left unchanged; only drafts can be edited)
    @MutationMapping
    public HttpResponse updateInvitation(
            @Argument Long invitationId,
            @Argument Long envelopeId,
            @Argument Map<String, Object> designJson,
            @Argument String renderedImageUrl) {
        try {
            invitationService.update(invitationId, new InvitationRequest(
                    null, null, envelopeId, designJson, renderedImageUrl
            ));
            return new HttpResponse(true, "Invitation updated successfully", HttpStatus.OK);
        } catch (EntityNotFoundException | IllegalArgumentException e) {
            return new HttpResponse(false, "Failed to update Invitation: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (IllegalStateException e) {
            return new HttpResponse(false, "Failed to update Invitation: " + e.getMessage(), HttpStatus.CONFLICT);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Send the Invitation to every guest that has not been sent one yet
    @MutationMapping
    public HttpResponse sendInvitation(@Argument Long invitationId) {
        try {
            int count = invitationService.send(invitationId);
            return new HttpResponse(true, "Invitation sent to " + count + " guest(s)", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Invitation not found: " + e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (IllegalArgumentException e) {
            return new HttpResponse(false, "Failed to send Invitation: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (IllegalStateException e) {
            return new HttpResponse(false, "Failed to send Invitation: " + e.getMessage(), HttpStatus.CONFLICT);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Create a new public link (the old link stops working)
    @MutationMapping
    public HttpResponse regenerateInvitationSlug(@Argument Long invitationId) {
        try {
            invitationService.regeneratePublicSlug(invitationId);
            return new HttpResponse(true, "Public link regenerated successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Invitation not found: " + e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Soft-delete an Invitation (its public link stops working)
    @MutationMapping
    public HttpResponse deleteInvitation(@Argument Long invitationId) {
        try {
            invitationService.softDelete(invitationId);
            return new HttpResponse(true, "Invitation soft-deleted successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Invitation not found: " + e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Permanently delete an Invitation record (must be soft-deleted first)
    @MutationMapping
    public HttpResponse permanentDeleteInvitation(@Argument Long invitationId) {
        try {
            invitationService.permanentDelete(invitationId);
            return new HttpResponse(true, "Invitation deleted successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Failed to delete Invitation: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (IllegalStateException e) {
            return new HttpResponse(false, "Failed to delete Invitation: " + e.getMessage(), HttpStatus.CONFLICT);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Restore a deleted Invitation
    @MutationMapping
    public HttpResponse restoreInvitation(@Argument Long invitationId) {
        try {
            invitationService.restore(invitationId);
            return new HttpResponse(true, "Invitation restored successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Invitation not found: " + e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (IllegalStateException e) {
            return new HttpResponse(false, "Failed to restore Invitation: " + e.getMessage(), HttpStatus.CONFLICT);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}