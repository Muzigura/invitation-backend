package com.Invitation.demo.responses;

import com.Invitation.demo.enums.ThemeAssetType;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ThemeAssetResponse {
    private Long id;
    private ThemeAssetType type;
    private String name;
    private String assetUrl;
    private List<String> colors;
    private LocalDateTime createdAt;
    private LocalDateTime deletedAt;
}