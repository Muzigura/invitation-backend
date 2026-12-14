package com.Invitation.demo.requests;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class MessageRequest {
    private Long eventId;
    private String inviteToken;
    private String body;
}