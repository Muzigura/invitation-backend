package com.Invitation.demo.responses;

import lombok.*;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class EventResponse {
    private Long id;
    private Long hostId;
    private String title;
    private String description;
    private LocalDateTime startsAt;
    private LocalDateTime endsAt;
    private String timezone;
    private String locationName;
    private String address;
    private Double lat;
    private Double lng;
    private String dressCode;
    private Integer guestCount;
    private Long invitationId;
    private String invitationSlug;
    private LocalDateTime createdAt;
    private LocalDateTime deletedAt;
}