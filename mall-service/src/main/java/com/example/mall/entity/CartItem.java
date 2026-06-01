package com.example.mall.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CartItem {

    private Long id;

    private Long userId;

    private Long packageId;

    private String packageName;

    private BigDecimal price;

    private Integer quantity;

    private LocalDateTime createTime;

}
