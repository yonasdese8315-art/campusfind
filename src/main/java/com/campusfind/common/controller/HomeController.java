package com.campusfind.common.controller;

import com.campusfind.common.response.ApiResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
public class HomeController {

    @GetMapping("/")
    public ApiResponse<Map<String, String>> home() {
        return ApiResponse.ok("Welcome to CampusFind!", Map.of("service", "CampusFind API", "status", "UP"));
    }
}
