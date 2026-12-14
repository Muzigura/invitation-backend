package com.Invitation.demo.requests;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class EnvelopeRequest {
    private String name;
    private String outerColor;
    private String linerImageUrl;
    private String previewUrl;
}