package com.zerok.echo.core.service.user;

import com.zerok.echo.core.domain.vo.UserInfoVO;
import org.springframework.stereotype.Service;


@Service
public interface  UserService {

    UserInfoVO getUserInfo(Long userId);
}
