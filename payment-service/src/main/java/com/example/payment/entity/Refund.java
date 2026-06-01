package com.example.payment.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class Refund {

    private Long id;

    private String refundNo;

    private Long paymentId;

    private Long orderId;

    private BigDecimal amount;

    private String status;

    private LocalDateTime createTime;

}
