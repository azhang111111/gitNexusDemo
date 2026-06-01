package com.example.social.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Map;

@FeignClient(name = "user-service", url = "http://localhost:8085")
public interface UserFeignClient {

    @PutMapping("/api/users/{id}/stats")
    Map<String, Object> updateUserStats(@PathVariable("id") Long id,
                                        @RequestBody Map<String, Object> body);
}
