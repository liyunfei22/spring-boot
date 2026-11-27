package com.liyf.shop.user.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.liyf.shop.common.exception.BizException;
import com.liyf.shop.security.RoleType;
import com.liyf.shop.user.converter.UserConverter;
import com.liyf.shop.user.dto.RegisterRequest;
import com.liyf.shop.user.entity.User;
import com.liyf.shop.user.mapper.UserMapper;
import com.liyf.shop.user.service.UserService;
import com.liyf.shop.user.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final UserConverter userConverter;

    @Override
    public UserVO register(RegisterRequest request) {
        Long count = userMapper.selectCount(
                new LambdaQueryWrapper<User>().eq(User::getUsername, request.getUsername()));
        if (count != null && count > 0) {
            throw new BizException("用户名已被占用");
        }

        User user = new User();
        user.setUsername(request.getUsername());
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setNickname((request.getNickname() == null || request.getNickname().isBlank())
                ? request.getUsername() : request.getNickname());
        user.setPhone(request.getPhone());
        user.setRole(RoleType.USER.name());
        user.setStatus(1);
        // create_time/update_time/create_by/update_by 由 MyMetaObjectHandler 自动填充
        userMapper.insert(user);
        return userConverter.toVO(user);
    }

    @Override
    public User getById(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new BizException("用户不存在");
        }
        return user;
    }

    @Override
    public UserVO getCurrentUserVO(Long userId) {
        return userConverter.toVO(getById(userId));
    }

    @Override
    public void updateAvatar(Long userId, String avatarUrl) {
        User user = new User();
        user.setId(userId);
        user.setAvatarUrl(avatarUrl);
        userMapper.updateById(user);
    }
}