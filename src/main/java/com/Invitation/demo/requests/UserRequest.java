package com.Invitation.demo.requests;

import com.Invitation.demo.enums.Role;
import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
@ToString(exclude = {"password", "currentPassword", "newPassword"})   // keep passwords out of logs
public class UserRequest {
    private String name;
    private String email;
    private String password;
    private String currentPassword;
    private String newPassword;
    private Role role;
}