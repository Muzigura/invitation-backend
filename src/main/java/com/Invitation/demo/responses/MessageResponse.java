package com.Invitation.demo.responses;

import com.Invitation.demo.enums.AuthorType;
import lombok.*;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class MessageResponse {
    private Long id;
    private Long eventId;
    private AuthorType authorType;
    private Long guestId;
    private String guestName;
    private String body;
    private LocalDateTime createdAt;
    private LocalDateTime deletedAt;
}