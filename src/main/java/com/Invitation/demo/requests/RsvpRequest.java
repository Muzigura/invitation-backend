package com.Invitation.demo.requests;

import com.Invitation.demo.enums.RsvpResponse;
import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class RsvpRequest {
    private String inviteToken;
    private RsvpResponse response;
    private Integer partySize;
    private String note;
}