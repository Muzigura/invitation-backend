package com.Invitation.demo.controllers;

import com.Invitation.demo.requests.ContactRequest;
import com.Invitation.demo.responses.ContactResponse;
import com.Invitation.demo.services.ContactService;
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
public class ContactController {

    private final ContactService contactService;

    // Get a single Contact record
    @QueryMapping
    public ContactResponse getContact(@Argument Long contactId) {
        return contactService.show(contactId);
    }

    // Get all Contact records of an owner (optionally filtered by group)
    @QueryMapping
    public List<ContactResponse> getContactsByOwner(@Argument Long ownerId, @Argument String groupName) {
        return contactService.findByOwner(ownerId, groupName);
    }

    // Get the distinct group names of an owner (for filter dropdowns)
    @QueryMapping
    public List<String> getContactGroups(@Argument Long ownerId) {
        return contactService.groups(ownerId);
    }

    // Get all soft-deleted Contact records of an owner (for restore)
    @QueryMapping
    public List<ContactResponse> getDeletedContactsByOwner(@Argument Long ownerId) {
        return contactService.deletedByOwner(ownerId);
    }

    // Add a Contact record
    @MutationMapping
    public HttpResponse addContact(
            @Argument Long ownerId,
            @Argument String name,
            @Argument String email,
            @Argument String groupName) {
        try {
            contactService.store(new ContactRequest(
                    ownerId, name, email, groupName
            ));
            return new HttpResponse(true, "Contact created successfully", HttpStatus.CREATED);
        } catch (EntityNotFoundException | IllegalArgumentException e) {
            return new HttpResponse(false, "Failed to create Contact: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Update a Contact record (null arguments are left unchanged; blank groupName clears the group)
    @MutationMapping
    public HttpResponse updateContact(
            @Argument Long contactId,
            @Argument String name,
            @Argument String email,
            @Argument String groupName) {
        try {
            contactService.update(contactId, new ContactRequest(
                    null, name, email, groupName
            ));
            return new HttpResponse(true, "Contact updated successfully", HttpStatus.OK);
        } catch (EntityNotFoundException | IllegalArgumentException e) {
            return new HttpResponse(false, "Failed to update Contact: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Soft-delete a Contact
    @MutationMapping
    public HttpResponse deleteContact(@Argument Long contactId) {
        try {
            contactService.softDelete(contactId);
            return new HttpResponse(true, "Contact soft-deleted successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Contact not found: " + e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Permanently delete a Contact record
    @MutationMapping
    public HttpResponse permanentDeleteContact(@Argument Long contactId) {
        try {
            contactService.permanentDelete(contactId);
            return new HttpResponse(true, "Contact deleted successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Failed to delete Contact: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Restore a deleted Contact
    @MutationMapping
    public HttpResponse restoreContact(@Argument Long contactId) {
        try {
            contactService.restore(contactId);
            return new HttpResponse(true, "Contact restored successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Contact not found: " + e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (IllegalStateException e) {
            return new HttpResponse(false, "Failed to restore Contact: " + e.getMessage(), HttpStatus.CONFLICT);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}