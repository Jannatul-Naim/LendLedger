package com.lendledger.controller;

import com.lendledger.dto.stats.DashboardResponse;
import com.lendledger.security.UserPrincipal;
import com.lendledger.service.StatsService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * GET /api/stats/dashboard?months=6 - numbers and chart data for the home page.
 * Answers 503 with a friendly message when the Python service is not running.
 */
@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/dashboard")
    public DashboardResponse dashboard(@AuthenticationPrincipal UserPrincipal principal,
                                       @RequestParam(defaultValue = "6") int months) {
        return statsService.dashboard(principal.getId(), months);
    }
}
