package com.Invitation.demo.responses;

import com.Invitation.demo.enums.OrderStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class OrderResponse {
    private Long id;
    private Long userId;
    private Long templateId;
    private String templateTitle;
    private BigDecimal amount;
    private String currency;
    private String provider;
    private String providerReference;
    private OrderStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime deletedAt;
}