package com.Invitation.demo.responses;

import lombok.*;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ContactResponse {
    private Long id;
    private Long ownerId;
    private String name;
    private String email;
    private String groupName;
    private LocalDateTime createdAt;
    private LocalDateTime deletedAt;
}