package com.zerok.echo.core.converter;

import com.zerok.echo.core.domain.entity.UserEntity;
import com.zerok.echo.core.domain.vo.UserInfoVO;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface UserConverter {


    UserInfoVO toUserInfoVO(UserEntity userEntity);
}