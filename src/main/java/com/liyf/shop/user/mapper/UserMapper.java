package com.liyf.shop.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.liyf.shop.user.entity.User;

/**
 * 用户 Mapper。继承 BaseMapper 即获得全部单表 CRUD；
 * 复杂 SQL（联表/对账）将来写 XML 放 src/main/resources/mapper/**。
 */
public interface UserMapper extends BaseMapper<User> {
}