package com.zerok.echo.core.service.user.impl;

import com.zerok.echo.common.core.exception.BizException;
import com.zerok.echo.common.core.exception.ErrorCode;
import com.zerok.echo.core.converter.UserConverter;
import com.zerok.echo.core.domain.entity.UserEntity;
import com.zerok.echo.core.domain.vo.UserInfoVO;
import com.zerok.echo.core.mapper.UserMapper;
import com.zerok.echo.core.service.user.UserService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

@Service
public class UserServiceImpl implements UserService {

    @Resource
    private UserMapper userMapper;

    @Resource
    private UserConverter userConverter; //注入MapStruct 转换器

    @Override
    public UserInfoVO getUserInfo(Long userId) {

        UserEntity userEntity = userMapper.selectById(userId);


        if (userEntity == null) {
            throw new BizException(ErrorCode.NOT_FOUND);
        }

        // 直接使用 MapStruct，不用自己 new VO 并 set 了
        return userConverter.toUserInfoVO(userEntity);
    }
}