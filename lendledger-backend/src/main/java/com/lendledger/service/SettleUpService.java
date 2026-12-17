package com.lendledger.service;

import com.lendledger.dto.group.SettleUpResponse;

/**
 * "Who should pay whom, so that everyone is even?" - calculated by the Python service.
 */
public interface SettleUpService {

    /**
     * @throws com.lendledger.exception.ExternalServiceException (503) if the Python service is not running
     */
    SettleUpResponse settleUp(Long userId, Long groupId);
}
