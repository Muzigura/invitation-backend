package com.Invitation.demo.responses;

import lombok.*;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class EnvelopeResponse {
    private Long id;
    private String name;
    private String outerColor;
    private String linerImageUrl;
    private String previewUrl;
    private LocalDateTime createdAt;
    private LocalDateTime deletedAt;
}