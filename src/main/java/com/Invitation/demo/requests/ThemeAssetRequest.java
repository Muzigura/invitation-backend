package com.Invitation.demo.requests;

import com.Invitation.demo.enums.ThemeAssetType;
import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class ThemeAssetRequest {
    private ThemeAssetType type;
    private String name;
    private String assetUrl;
}