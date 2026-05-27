package com.example.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ServicePackage {

    private Long id;

    private String name;

    private String description;

    private BigDecimal price;

    private Integer validDays;

    private Integer status;

}
