package com.example.eventflow_backend.dto.payment;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CreatePaymentOrderResponse {

    private String orderId;

    private Double amount;

    private String currency;

    private String keyId;

    private String paymentId;
}