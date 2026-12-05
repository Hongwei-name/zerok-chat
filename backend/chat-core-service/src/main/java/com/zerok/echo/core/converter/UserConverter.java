package com.zerok.echo.core.converter;

import com.zerok.echo.core.domain.entity.UserEntity;
import com.zerok.echo.core.domain.vo.UserInfoVO;
import org.mapstruct.Mapper;

@Mapper(componentModel = "spring")
public interface UserConverter {

    /**
     * 将实体类转为视图对象
     */
    UserInfoVO toUserInfoVO(UserEntity userEntity);
}