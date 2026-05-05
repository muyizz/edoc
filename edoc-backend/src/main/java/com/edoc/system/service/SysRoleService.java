package com.edoc.system.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.edoc.common.exception.BusinessException;
import com.edoc.system.entity.SysRole;
import com.edoc.system.mapper.SysRoleMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SysRoleService extends ServiceImpl<SysRoleMapper, SysRole> {

    private final JdbcTemplate jdbcTemplate;

    public SysRoleService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional
    public void assignMenus(String roleId, List<String> menuIds) {
        jdbcTemplate.update("DELETE FROM sys_role_menu WHERE role_id = ?", roleId);
        if (menuIds != null && !menuIds.isEmpty()) {
            for (String menuId : menuIds) {
                jdbcTemplate.update("INSERT INTO sys_role_menu (role_id, menu_id) VALUES (?, ?)", roleId, menuId);
            }
        }
    }

    public List<String> getRoleMenuIds(String roleId) {
        return jdbcTemplate.queryForList(
                "SELECT menu_id FROM sys_role_menu WHERE role_id = ?", String.class, roleId);
    }

    @Override
    public boolean save(SysRole role) {
        if (lambdaQuery().eq(SysRole::getCode, role.getCode()).count() > 0) {
            throw new BusinessException("角色编码已存在");
        }
        return super.save(role);
    }
}
