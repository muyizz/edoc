package com.edoc.common.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.edoc.system.entity.SysUser;
import com.edoc.system.mapper.SysMenuMapper;
import com.edoc.system.mapper.SysRoleMapper;
import com.edoc.system.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final SysUserMapper userMapper;
    private final SysRoleMapper roleMapper;
    private final SysMenuMapper menuMapper;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        SysUser user = userMapper.selectOne(
                new LambdaQueryWrapper<SysUser>().eq(SysUser::getUsername, username));
        if (user == null) {
            throw new UsernameNotFoundException("用户不存在");
        }
        if (user.getStatus() == null || user.getStatus() == 0) {
            throw new UsernameNotFoundException("用户已被禁用");
        }
        Set<String> permissions = menuMapper.getPermissionsByUserId(user.getId());
        if (Boolean.TRUE.equals(user.getIsAdmin())) {
            permissions = menuMapper.getAllPermissions();
        }
        return new LoginUser(user, permissions);
    }
}
