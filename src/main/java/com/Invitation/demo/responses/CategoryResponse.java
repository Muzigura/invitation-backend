package com.Invitation.demo.responses;

import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CategoryResponse {
    private Long id;
    private String name;
    private String slug;
    private String coverImageUrl;
    private Integer sortOrder;
    private Long parentId;
    private List<CategoryResponse> children;
    private LocalDateTime createdAt;
    private LocalDateTime deletedAt;
}