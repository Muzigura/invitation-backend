package com.Invitation.demo.responses;

import com.Invitation.demo.enums.AssetType;
import lombok.*;

import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class AssetResponse {
    private Long id;
    private Long ownerId;
    private String url;
    private String contentType;
    private Long sizeBytes;
    private AssetType type;
    private LocalDateTime createdAt;
    private LocalDateTime deletedAt;
}