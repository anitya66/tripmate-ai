
package com.tripmateai.modules.health.controller;

import com.tripmateai.common.response.ApiResponse;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/health")
public class HealthController {

    @GetMapping
    public ResponseEntity<ApiResponse<Map<String, String>>> checkHealth() {

        Map<String, String> healthData = Map.of(
                "status", "UP",
                "application", "TripMate AI Backend"
        );

        ApiResponse<Map<String, String>> response = new ApiResponse<>(
                true,
                "Application is running successfully",
                healthData
        );

        return ResponseEntity.ok(response);
    }

    
}