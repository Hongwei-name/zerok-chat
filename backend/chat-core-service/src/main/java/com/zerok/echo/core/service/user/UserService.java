package com.zerok.echo.core.service.user;

import com.zerok.echo.core.domain.vo.UserInfoVO;
import org.springframework.stereotype.Service;

/** 负责用户资料和面向账户的领域操作。 */
@Service
public interface  UserService {

    UserInfoVO getUserInfo(Long userId);
}
