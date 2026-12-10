package com.zerok.echo.auth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zerok.echo.auth.domain.entity.AccountEntity;
import org.apache.ibatis.annotations.Mapper;


@Mapper
public interface AccountMapper extends BaseMapper<AccountEntity> {
}
