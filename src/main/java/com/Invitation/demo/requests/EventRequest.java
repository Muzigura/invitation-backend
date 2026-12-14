package com.Invitation.demo.requests;

import lombok.*;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class EventRequest {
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
}