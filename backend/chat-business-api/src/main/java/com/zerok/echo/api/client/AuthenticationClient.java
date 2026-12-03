package com.zerok.echo.api.client;

import com.zerok.echo.api.dto.LoginRequestDTO;
import com.zerok.echo.api.vo.LoginResultVO;

/** In-process or remote authentication contract used by API-facing adapters. */
public interface AuthenticationClient {
    LoginResultVO login(LoginRequestDTO request);
}
