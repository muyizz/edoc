package com.edoc.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.edoc.common.dto.PageResult;
import com.edoc.common.exception.BusinessException;
import com.edoc.system.entity.SysUser;
import com.edoc.system.mapper.SysUserMapper;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class SysUserService extends ServiceImpl<SysUserMapper, SysUser> {

    private final PasswordEncoder passwordEncoder;

    public SysUserService(PasswordEncoder passwordEncoder) {
        this.passwordEncoder = passwordEncoder;
    }

    public PageResult<SysUser> page(int page, int size, String keyword, String deptId) {
        LambdaQueryWrapper<SysUser> w = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            w.and(wp -> wp.like(SysUser::getUsername, keyword)
                    .or().like(SysUser::getNickname, keyword)
                    .or().like(SysUser::getEmail, keyword));
        }
        if (StringUtils.hasText(deptId)) {
            w.eq(SysUser::getDeptId, deptId);
        }
        w.orderByDesc(SysUser::getCreatedAt);
        Page<SysUser> p = page(new Page<>(page, size), w);
        p.getRecords().forEach(u -> u.setPassword(null));
        return PageResult.of(p);
    }

    @Transactional
    public void create(SysUser user) {
        if (lambdaQuery().eq(SysUser::getUsername, user.getUsername()).count() > 0) {
            throw new BusinessException("用户名已存在");
        }
        user.setPassword(passwordEncoder.encode(user.getPassword()));
        user.setStatus(1);
        user.setIsAdmin(false);
        save(user);
    }

    @Transactional
    public void updateUser(SysUser user) {
        if (user.getPassword() != null && !user.getPassword().isEmpty()) {
            user.setPassword(passwordEncoder.encode(user.getPassword()));
        } else {
            user.setPassword(null);
        }
        updateById(user);
        if (user.getPassword() != null) {
            user.setPassword(null);
        }
    }

    @Transactional
    public void changePassword(String userId, String oldPwd, String newPwd) {
        SysUser user = getById(userId);
        if (!passwordEncoder.matches(oldPwd, user.getPassword())) {
            throw new BusinessException("原密码错误");
        }
        user.setPassword(passwordEncoder.encode(newPwd));
        updateById(user);
    }

    public SysUser getByUsername(String username) {
        return lambdaQuery().eq(SysUser::getUsername, username).one();
    }

    public java.util.List<SysUser> search(String keyword) {
        return lambdaQuery()
                .like(SysUser::getUsername, keyword).or()
                .like(SysUser::getNickname, keyword).or()
                .like(SysUser::getEmail, keyword)
                .last("LIMIT 20")
                .list().stream().peek(u -> u.setPassword(null)).toList();
    }
}
