package com.zerok.echo.api.client;

import com.zerok.echo.api.vo.UserSummaryVO;


public interface UserDirectoryClient {
    UserSummaryVO findSummaryById(Long userId);
}
