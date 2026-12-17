package com.lendledger.service;

import com.lendledger.dto.stats.DashboardResponse;

/**
 * Dashboard statistics (Update 3). The numbers are calculated by the Python service with pandas.
 */
public interface StatsService {

    /**
     * @param months how many months the "lent vs borrowed" chart shows (1-24)
     * @throws com.lendledger.exception.ExternalServiceException (503) if the Python service is not running
     */
    DashboardResponse dashboard(Long userId, int months);
}
