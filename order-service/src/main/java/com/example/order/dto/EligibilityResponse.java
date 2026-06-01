package com.example.order.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EligibilityResponse {

    private boolean eligible;

    private String reason;

    private PackageDTO packageInfo;

    public static EligibilityResponse allow(PackageDTO packageInfo) {
        return new EligibilityResponse(true, "可以购买", packageInfo);
    }

    public static EligibilityResponse deny(String reason) {
        return new EligibilityResponse(false, reason, null);
    }

    public static EligibilityResponse deny(String reason, PackageDTO packageInfo) {
        return new EligibilityResponse(false, reason, packageInfo);
    }

}
