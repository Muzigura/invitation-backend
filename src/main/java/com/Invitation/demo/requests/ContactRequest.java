package com.Invitation.demo.requests;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ContactRequest {
    private Long ownerId;
    private String name;
    private String email;
    private String groupName;
}