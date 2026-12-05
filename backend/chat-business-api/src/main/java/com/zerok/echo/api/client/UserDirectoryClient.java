package com.zerok.echo.api.client;

import com.zerok.echo.api.vo.UserSummaryVO;

/** 用于读取最小用户资料信息的跨模块契约。 */
public interface UserDirectoryClient {
    UserSummaryVO findSummaryById(Long userId);
}
