package com.Invitation.demo.responses;

import com.Invitation.demo.enums.GuestStatus;
import com.Invitation.demo.enums.RsvpResponse;
import lombok.*;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class GuestResponse {
    private Long id;
    private Long eventId;
    private String name;
    private String email;
    private String phone;
    private String inviteToken;
    private Integer plusOnesAllowed;
    private GuestStatus status;
    private LocalDateTime lastEmailedAt;
    private LocalDateTime openedAt;
    private RsvpResponse rsvpResponse;
    private Integer rsvpPartySize;
    private String rsvpNote;
    private LocalDateTime respondedAt;
    private LocalDateTime createdAt;
    private LocalDateTime deletedAt;
}