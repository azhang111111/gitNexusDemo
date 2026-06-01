package com.example.interaction.feign;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.Map;

@FeignClient(name = "post-service", url = "http://localhost:8086")
public interface PostFeignClient {

    @PutMapping("/api/posts/{id}/stats")
    Map<String, Object> updatePostStats(@PathVariable("id") Long id,
                                        @RequestBody Map<String, Object> body);
}
