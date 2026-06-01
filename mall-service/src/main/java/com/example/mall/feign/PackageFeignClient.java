package com.example.mall.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.Map;

@FeignClient(name = "package-service", url = "http://localhost:8082")
public interface PackageFeignClient {

    @GetMapping("/api/packages/{id}")
    Map<String, Object> getPackageById(@PathVariable("id") Long id);

}
