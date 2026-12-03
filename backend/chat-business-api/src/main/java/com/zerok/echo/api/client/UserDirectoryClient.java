package com.zerok.echo.api.client;

import com.zerok.echo.api.vo.UserSummaryVO;

/** Cross-module read contract for minimal user profile information. */
public interface UserDirectoryClient {
    UserSummaryVO findSummaryById(Long userId);
}
