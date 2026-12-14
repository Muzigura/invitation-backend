package com.Invitation.demo.requests;

import lombok.*;

import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class InvitationRequest {
    private Long eventId;
    private Long templateId;
    private Long envelopeId;
    private Map<String, Object> designJson;
    private String renderedImageUrl;
}