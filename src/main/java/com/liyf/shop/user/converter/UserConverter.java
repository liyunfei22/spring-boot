package com.liyf.shop.user.converter;

import com.liyf.shop.user.entity.User;
import com.liyf.shop.user.vo.UserVO;
import org.mapstruct.Mapper;

import java.util.List;

/**
 * User -> UserVO 转换。MapStruct 在编译期生成实现（componentModel=spring 让它成为 Spring Bean），
 * 既不手写 setter，也没有运行时反射开销，字段对不上还会在编译期报错。
 */
@Mapper(componentModel = "spring")
public interface UserConverter {

    UserVO toVO(User user);

    List<UserVO> toVOList(List<User> users);
}