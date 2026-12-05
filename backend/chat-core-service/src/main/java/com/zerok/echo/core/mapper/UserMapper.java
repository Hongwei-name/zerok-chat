package com.zerok.echo.core.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zerok.echo.core.domain.entity.UserEntity;

/** 用户资料的持久化映射器。 */
public interface UserMapper extends BaseMapper<UserEntity> {
//    继承BaseMapper后，就自动拥有了 insert, delete, update, selectById 等方法
}
