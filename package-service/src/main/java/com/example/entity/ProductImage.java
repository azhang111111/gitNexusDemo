package com.example.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProductImage {

    private Long id;

    private Long packageId;

    private String imageUrl;

    private String imageType;

    private Integer sortOrder;

    private LocalDateTime createTime;

}
