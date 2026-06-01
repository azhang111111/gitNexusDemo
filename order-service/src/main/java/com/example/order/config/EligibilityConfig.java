package com.example.order.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Data
@Component
@ConfigurationProperties(prefix = "eligibility")
public class EligibilityConfig {

    private List<Long> whitelistUserIds = new ArrayList<>();

    private List<Long> blacklistUserIds = new ArrayList<>();

    private int maxPurchasesPerUser = 5;

}
