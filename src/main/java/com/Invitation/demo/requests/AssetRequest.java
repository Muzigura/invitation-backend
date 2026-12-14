package com.Invitation.demo.requests;

import com.Invitation.demo.enums.AssetType;
import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AssetRequest {
    private Long ownerId;
    private String url;
    private String contentType;
    private Long sizeBytes;
    private AssetType type;
}