package com.edoc.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.edoc.system.entity.SysMenu;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Set;

@Mapper
public interface SysMenuMapper extends BaseMapper<SysMenu> {

    @Select("""
        SELECT DISTINCT m.permission_code FROM sys_menu m
        JOIN sys_role_menu rm ON m.id = rm.menu_id
        JOIN sys_user_role ur ON rm.role_id = ur.role_id
        WHERE ur.user_id = #{userId} AND m.permission_code IS NOT NULL AND m.permission_code != ''
    """)
    Set<String> getPermissionsByUserId(String userId);

    @Select("SELECT permission_code FROM sys_menu WHERE permission_code IS NOT NULL AND permission_code != ''")
    Set<String> getAllPermissions();

    @Select("""
        SELECT DISTINCT m.* FROM sys_menu m
        JOIN sys_role_menu rm ON m.id = rm.menu_id
        JOIN sys_user_role ur ON rm.role_id = ur.role_id
        WHERE ur.user_id = #{userId} AND m.status = 1
        ORDER BY m.sort
    """)
    List<SysMenu> getMenusByUserId(String userId);
}
