package com.Invitation.demo.graphql;

import com.Invitation.demo.entities.*;
import com.Invitation.demo.enums.GuestStatus;
import com.Invitation.demo.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;

@Controller
@RequiredArgsConstructor
public class PublicInvitationController {

    private final InvitationRepository invitations;
    private final GuestRepository guests;

    /** Maps to the GraphQL type PublicInvitation (no host or guest data leaks). */
    public record PublicInvitation(String title, LocalDateTime startsAt, String timezone,
                                   String locationName, String address, String dressCode,
                                   Map<String, Object> designJson, String renderedImageUrl,
                                   Envelope envelope) {}

    public record RsvpInput(com.Invitation.demo.enums.RsvpResponse response, Integer partySize, String note) {}

    @QueryMapping
    @Transactional(readOnly = true)
    public PublicInvitation publicInvitation(@Argument String slug) {
        return invitations.findByPublicSlug(slug).map(i -> {
            Event e = i.getEvent();
            return new PublicInvitation(e.getTitle(), e.getStartsAt(), e.getTimezone(),
                    e.getLocationName(), e.getAddress(), e.getDressCode(),
                    i.getDesignJson(), i.getRenderedImageUrl(), i.getEnvelope());
        }).orElse(null);
    }

    @MutationMapping
    @Transactional
    public Rsvp submitRsvp(@Argument String inviteToken, @Argument RsvpInput input) {
        Guest guest = guests.findByInviteToken(inviteToken)
                .orElseThrow(() -> new IllegalArgumentException("Invalid invite link"));

        Rsvp rsvp = guest.getRsvp() != null ? guest.getRsvp() : new Rsvp();
        rsvp.setGuest(guest);
        rsvp.setResponse(input.response());
        rsvp.setPartySize(Math.min(input.partySize() == null ? 1 : input.partySize(),
                1 + guest.getPlusOnesAllowed()));
        rsvp.setNote(input.note());
        rsvp.setRespondedAt(LocalDateTime.now());

        guest.setRsvp(rsvp);
        guest.setStatus(GuestStatus.RESPONDED);
        guests.save(guest);
        return rsvp;
    }
}
