package com.campusfind.matching.controller;

import com.campusfind.common.response.ApiResponse;
import com.campusfind.matching.dto.MatchCandidateResponse;
import com.campusfind.matching.service.MatchingService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/matches")
@io.swagger.v3.oas.annotations.security.SecurityRequirement(name = "bearerAuth")
public class MatchingController {
    private final MatchingService matchingService;

    public MatchingController(MatchingService matchingService) {
        this.matchingService = matchingService;
    }

    @GetMapping
    public ApiResponse<List<MatchCandidateResponse>> getCandidates(@RequestParam UUID reportId) {
        return ApiResponse.ok("Potential item matches retrieved", matchingService.findCandidates(reportId));
    }
}
