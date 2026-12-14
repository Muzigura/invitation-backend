package com.Invitation.demo.requests;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class GuestRequest {
    private Long eventId;
    private String name;
    private String email;
    private String phone;
    private Integer plusOnesAllowed;
}