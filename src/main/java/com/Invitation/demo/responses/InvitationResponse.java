package com.Invitation.demo.responses;

import com.Invitation.demo.enums.InvitationStatus;
import lombok.*;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class InvitationResponse {
    private Long id;
    private Long eventId;
    private Long templateId;
    private Long envelopeId;
    private Map<String, Object> designJson;
    private String renderedImageUrl;
    private String publicSlug;
    private InvitationStatus status;
    private LocalDateTime sentAt;
    private LocalDateTime createdAt;
    private LocalDateTime deletedAt;
}