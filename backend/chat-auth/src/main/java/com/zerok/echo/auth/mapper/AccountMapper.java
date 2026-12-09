package com.zerok.echo.auth.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.zerok.echo.auth.domain.entity.AccountEntity;
import org.apache.ibatis.annotations.Mapper;

/** 账户记录的数据库访问契约。 */
@Mapper
public interface AccountMapper extends BaseMapper<AccountEntity> {
}
