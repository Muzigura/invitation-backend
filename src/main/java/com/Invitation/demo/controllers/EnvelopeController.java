package com.Invitation.demo.controllers;

import com.Invitation.demo.requests.EnvelopeRequest;
import com.Invitation.demo.responses.EnvelopeResponse;
import com.Invitation.demo.services.EnvelopeService;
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
public class EnvelopeController {

    private final EnvelopeService envelopeService;

    // Get a single Envelope record
    @QueryMapping
    public EnvelopeResponse getEnvelope(@Argument Long envelopeId) {
        return envelopeService.show(envelopeId);
    }

    // Get all Envelope records
    @QueryMapping
    public List<EnvelopeResponse> getEnvelopes() {
        return envelopeService.index();
    }

    // Get all soft-deleted Envelope records (for restore)
    @QueryMapping
    public List<EnvelopeResponse> getDeletedEnvelopes() {
        return envelopeService.deleted();
    }

    // Add an Envelope record
    @MutationMapping
    public HttpResponse addEnvelope(
            @Argument String name,
            @Argument String outerColor,
            @Argument String linerImageUrl,
            @Argument String previewUrl) {
        try {
            envelopeService.store(new EnvelopeRequest(
                    name, outerColor, linerImageUrl, previewUrl
            ));
            return new HttpResponse(true, "Envelope created successfully", HttpStatus.CREATED);
        } catch (EntityNotFoundException | IllegalArgumentException e) {
            return new HttpResponse(false, "Failed to create Envelope: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Update an Envelope record (null arguments are left unchanged; blank clears an optional field)
    @MutationMapping
    public HttpResponse updateEnvelope(
            @Argument Long envelopeId,
            @Argument String name,
            @Argument String outerColor,
            @Argument String linerImageUrl,
            @Argument String previewUrl) {
        try {
            envelopeService.update(envelopeId, new EnvelopeRequest(
                    name, outerColor, linerImageUrl, previewUrl
            ));
            return new HttpResponse(true, "Envelope updated successfully", HttpStatus.OK);
        } catch (EntityNotFoundException | IllegalArgumentException e) {
            return new HttpResponse(false, "Failed to update Envelope: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Soft-delete an Envelope (hidden from the gallery; existing invitations keep using it)
    @MutationMapping
    public HttpResponse deleteEnvelope(@Argument Long envelopeId) {
        try {
            envelopeService.softDelete(envelopeId);
            return new HttpResponse(true, "Envelope soft-deleted successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Envelope not found: " + e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Permanently delete an Envelope record
    @MutationMapping
    public HttpResponse permanentDeleteEnvelope(@Argument Long envelopeId) {
        try {
            envelopeService.permanentDelete(envelopeId);
            return new HttpResponse(true, "Envelope deleted successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Failed to delete Envelope: " + e.getMessage(), HttpStatus.BAD_REQUEST);
        } catch (IllegalStateException e) {
            return new HttpResponse(false, "Failed to delete Envelope: " + e.getMessage(), HttpStatus.CONFLICT);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    // Restore a deleted Envelope
    @MutationMapping
    public HttpResponse restoreEnvelope(@Argument Long envelopeId) {
        try {
            envelopeService.restore(envelopeId);
            return new HttpResponse(true, "Envelope restored successfully", HttpStatus.OK);
        } catch (EntityNotFoundException e) {
            return new HttpResponse(false, "Envelope not found: " + e.getMessage(), HttpStatus.NOT_FOUND);
        } catch (IllegalStateException e) {
            return new HttpResponse(false, "Failed to restore Envelope: " + e.getMessage(), HttpStatus.CONFLICT);
        } catch (Exception e) {
            return new HttpResponse(false, "An error occurred: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}