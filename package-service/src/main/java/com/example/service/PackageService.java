package com.example.service;

import com.example.entity.ServicePackage;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class PackageService {

    private final Map<Long, ServicePackage> packageMap = new ConcurrentHashMap<>();

    public PackageService() {
        initMockData();
    }

    private void initMockData() {
        ServicePackage package1 = new ServicePackage(1L, "基础套餐", "包含基础功能", new BigDecimal("99.00"), 30, 1);
        ServicePackage package2 = new ServicePackage(2L, "高级套餐", "包含高级功能", new BigDecimal("199.00"), 90, 1);
        ServicePackage package3 = new ServicePackage(3L, "豪华套餐", "包含所有功能", new BigDecimal("299.00"), 365, 1);
        ServicePackage package4 = new ServicePackage(4L, "体验套餐", "7天体验", new BigDecimal("9.90"), 7, 0);
        packageMap.put(1L, package1);
        packageMap.put(2L, package2);
        packageMap.put(3L, package3);
        packageMap.put(4L, package4);
    }

    public List<ServicePackage> getAllPackages() {
        return new ArrayList<>(packageMap.values());
    }

    public ServicePackage getPackageById(Long id) {
        return packageMap.get(id);
    }

    public List<ServicePackage> getAvailablePackages() {
        List<ServicePackage> result = new ArrayList<>();
        for (ServicePackage pkg : packageMap.values()) {
            if (pkg.getStatus().equals(1)) {
                result.add(pkg);
            }
        }
        return result;
    }

}
