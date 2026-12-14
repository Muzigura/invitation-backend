package com.Invitation.demo.responses;

import com.Invitation.demo.enums.RsvpResponse;
import lombok.*;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class RsvpDetailResponse {
    private Long id;
    private Long guestId;
    private String guestName;
    private Long eventId;
    private RsvpResponse response;
    private Integer partySize;
    private String note;
    private LocalDateTime respondedAt;
    private LocalDateTime createdAt;
    private LocalDateTime deletedAt;
}