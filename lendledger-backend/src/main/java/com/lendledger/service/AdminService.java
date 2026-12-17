package com.lendledger.service;

import com.lendledger.dto.admin.AdminOverviewResponse;
import com.lendledger.dto.admin.AdminUserResponse;
import com.lendledger.dto.common.PageResponse;
import org.springframework.data.domain.Pageable;

/**
 * Read-only numbers for the ADMIN role (Update 3).
 * The admin sees counts and the user list - never other people's records or messages.
 */
public interface AdminService {

    AdminOverviewResponse overview();

    PageResponse<AdminUserResponse> users(String search, Pageable pageable);
}
