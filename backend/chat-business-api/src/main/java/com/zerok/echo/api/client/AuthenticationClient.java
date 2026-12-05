package com.zerok.echo.api.client;

import com.zerok.echo.api.dto.LoginRequestDTO;
import com.zerok.echo.api.vo.LoginResultVO;

/** 供 API 适配器使用的进程内或远程认证契约。 */
public interface AuthenticationClient {
    LoginResultVO login(LoginRequestDTO request);
}
