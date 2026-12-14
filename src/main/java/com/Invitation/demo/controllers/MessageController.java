package com.Invitation.demo.controllers;

import com.Invitation.demo.requests.MessageRequest;
import com.Invitation.demo.responses.MessageResponse;
import com.Invitation.demo.services.MessageService;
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
public class MessageController {

    private final MessageService messageService;

    // Get a single Message record
    @QueryMapping
    public MessageResponse getMessage(@Argument Long messageId) {
        return messageService.show(messageId);
    }

    // Get all Message records of an event (host view)
    @QueryMapping
    public List<MessageResponse> getMessagesByEvent(@Argument Long eventId) {
        return messageService.findByEvent(eventId);
    }

    // Get the Message thread of an event using a guest's invite token (guest view, no login)
    @QueryMapping
    public List<MessageResponse> getMessagesByInviteToken(@Argument String inviteToken) {
        return messageService.findByInviteToken(inviteToken);
    }

    // Get all soft-deleted Message records of an event (for restore)
    @QueryMapping
    public List<MessageResponse> getDeletedMessagesByEvent(@Argument Long eventId) {
        return messageService.deletedByEvent(eventId);
    }

    // Add a Message record written by the host
    @MutationMapping
    public HttpResponse addMessage(
            @Argument Long eventId,
            @Argument String body) {
        try {
            messageService.storeFromHost(new MessageRequest(eventId, null, body));
            return new HttpResponse(true, "Message created successfully", HttpStatus.CREATED);
        } catch (EntityNotFoundException | IllegalArgumentException e) {
            return new HttpResponse(false, "Failed to create Message: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Add a Message record written by a guest (identified by the invite token)
    @MutationMapping
    public HttpResponse addGuestMessage(
            @Argument String inviteToken,
            @Argument String body) {
        try {
            messageService.storeFromGuest(new MessageRequest(null, inviteToken, body));
            return new HttpResponse(true, "Message created successfully", HttpStatus.CREATED);
        } catch (EntityNotFoundException | IllegalArgumentException e) {
            return new HttpResponse(false, "Failed to create Message: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (IllegalStateException e) {
            return new HttpResponse(false, "Failed to create Message: " + e.getMessage(), HttpStatus.TOO_MANY_REQUESTS);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Update the text of a Message record
    @MutationMapping
    public HttpResponse updateMessage(
            @Argument Long messageId,
            @Argument String body) {
        try {
            messageService.update(messageId, new MessageRequest(null, null, body));
            return new HttpResponse(true, "Message updated successfully", HttpStatus.OK);
        } catch (EntityNotFoundException | IllegalArgumentException e) {
            return new HttpResponse(false, "Failed to update Message: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Soft-delete a Message
    @MutationMapping
    public HttpResponse deleteMessage(@Argument Long messageId) {
        try {
            messageService.softDelete(messageId);
            return new HttpResponse(true, "Message soft-deleted successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Message not found: " + e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Permanently delete a Message record
    @MutationMapping
    public HttpResponse permanentDeleteMessage(@Argument Long messageId) {
        try {
            messageService.permanentDelete(messageId);
            return new HttpResponse(true, "Message deleted successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Failed to delete Message: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Restore a deleted Message
    @MutationMapping
    public HttpResponse restoreMessage(@Argument Long messageId) {
        try {
            messageService.restore(messageId);
            return new HttpResponse(true, "Message restored successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Message not found: " + e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (IllegalStateException e) {
            return new HttpResponse(false, "Failed to restore Message: " + e.getMessage(), HttpStatus.CONFLICT);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}