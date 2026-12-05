package com.energystart.prod.controller;

import com.energystart.prod.dto.FrontendLinkingDTO;
import com.energystart.prod.service.PortfolioPerformanceService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Provides the input data used for portfolio performance.
 */
@RestController
@RequestMapping("/api/portfolioPerformance")
public class PortfolioPerformanceController {

    private final PortfolioPerformanceService portfolioPerformanceService;

    public PortfolioPerformanceController(PortfolioPerformanceService portfolioPerformanceService) {
        this.portfolioPerformanceService = portfolioPerformanceService;
    }

    /**
     * Returns the signed-in user's property IDs for portfolio performance.
     */
    @GetMapping("/input")
    private ResponseEntity<FrontendLinkingDTO.PortfolioPerformanceInput> getPortfolioPerformance(
            @AuthenticationPrincipal Jwt jwt
            ){
        FrontendLinkingDTO.PortfolioPerformanceInput result = portfolioPerformanceService.getPortfolioPerformanceInput(
                jwt.getSubject()
        );

        return ResponseEntity.ok(result);
    }

}
