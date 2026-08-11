package com.campus.market.dto;

import jakarta.validation.constraints.NotNull;

/**
 * Administrator request for enabling or disabling an account.
 */
public record AdminUserStatusRequest(
        @NotNull(message = "启用状态不能为空") Boolean enabled
) {
}
