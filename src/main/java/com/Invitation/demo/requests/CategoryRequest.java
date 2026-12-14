package com.Invitation.demo.requests;

import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CategoryRequest {
    private String name;
    private String slug;
    private String coverImageUrl;
    private Integer sortOrder;
    private Long parentId;
}