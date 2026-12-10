package com.zerok.echo.api.client;

import com.zerok.echo.api.dto.LoginRequestDTO;
import com.zerok.echo.api.vo.LoginResultVO;


public interface AuthenticationClient {
    LoginResultVO login(LoginRequestDTO request);
}
