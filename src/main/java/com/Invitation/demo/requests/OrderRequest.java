package com.Invitation.demo.requests;

import com.Invitation.demo.enums.OrderStatus;
import lombok.*;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class OrderRequest {
    private Long userId;
    private Long templateId;
    private OrderStatus status;
    private String providerReference;
}