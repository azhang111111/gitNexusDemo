package com.example.order.feign;

import com.example.order.dto.PackageDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.Map;

@FeignClient(name = "package-service", url = "http://localhost:8082")
public interface PackageClient {

    @GetMapping("/api/packages/{id}")
    PackageDTO getPackageById(@PathVariable("id") Long id);

    @GetMapping("/api/packages/{id}/availability")
    Map<String, Boolean> getPackageAvailability(@PathVariable("id") Long id);

}
