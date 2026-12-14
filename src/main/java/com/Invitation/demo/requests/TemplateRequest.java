package com.Invitation.demo.requests;

import lombok.*;

import java.math.BigDecimal;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TemplateRequest {
    private String title;
    private String slug;
    private Long categoryId;
    private String previewUrl;
    private Boolean premium;
    private BigDecimal price;
    private Map<String, Object> designJson;
}