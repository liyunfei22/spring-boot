package com.liyf.shop.security;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.liyf.shop.user.entity.User;
import com.liyf.shop.user.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

/**
 * 从库里加载用户。供两个场景用：
 * <ul>
 *   <li>登录：DaoAuthenticationProvider 调 {@link #loadUserByUsername} 匹配密码</li>
 *   <li>校验 JWT：每请求按 userId 重新加载，保证角色/禁用状态即时生效</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UserMapper userMapper;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        User user = userMapper.selectOne(new LambdaQueryWrapper<User>().eq(User::getUsername, username));
        if (user == null) {
            // 不区分"用户不存在"和"密码错误"，避免向攻击者泄露账号是否存在
            throw new UsernameNotFoundException("用户名或密码错误");
        }
        return new SecurityUser(user);
    }

    /** JWT 校验路径用：按主键加载（MyBatis-Plus 的 @TableLogic 会自动过滤已删用户）。 */
    public SecurityUser loadById(Long userId) {
        User user = userMapper.selectById(userId);
        if (user == null) {
            throw new UsernameNotFoundException("用户不存在");
        }
        return new SecurityUser(user);
    }
}