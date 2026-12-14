package com.Invitation.demo.responses;

import com.Invitation.demo.enums.TemplateStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class TemplateResponse {
    private Long id;
    private String title;
    private String slug;
    private Long categoryId;
    private String categoryName;
    private String categorySlug;
    private String previewUrl;
    private boolean premium;
    private BigDecimal price;
    private TemplateStatus status;
    private Map<String, Object> designJson;
    private LocalDateTime createdAt;
    private LocalDateTime deletedAt;
}