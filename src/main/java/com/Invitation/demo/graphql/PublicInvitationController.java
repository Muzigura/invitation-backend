package com.Invitation.demo.graphql;

import com.Invitation.demo.entities.Envelope;
import com.Invitation.demo.entities.Event;
import com.Invitation.demo.enums.InvitationStatus;
import com.Invitation.demo.repository.InvitationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;

@Controller
@RequiredArgsConstructor
public class PublicInvitationController {

    private final InvitationRepository invitations;

    // maps to the GraphQL type PublicInvitation (no host or guest data leaks)
    public record PublicInvitation(String title, LocalDateTime startsAt, String timezone,
                                   String locationName, String address, String dressCode,
                                   Map<String, Object> designJson, String renderedImageUrl,
                                   Envelope envelope) {}

    // only invitations that were sent, and whose invitation and event are not deleted
    @QueryMapping
    @Transactional(readOnly = true)
    public PublicInvitation publicInvitation(@Argument String slug) {
        return invitations.findByPublicSlug(slug)
                .filter(i -> i.getDeletedAt() == null
                        && i.getStatus() == InvitationStatus.SENT
                        && i.getEvent().getDeletedAt() == null)
                .map(i -> {
                    Event e = i.getEvent();
                    return new PublicInvitation(e.getTitle(), e.getStartsAt(), e.getTimezone(),
                            e.getLocationName(), e.getAddress(), e.getDressCode(),
                            i.getDesignJson(), i.getRenderedImageUrl(), i.getEnvelope());
                })
                .orElse(null);
    }
}