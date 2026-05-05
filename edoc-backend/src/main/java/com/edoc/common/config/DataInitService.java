package com.edoc.common.config;

import com.edoc.system.entity.SysMenu;
import com.edoc.system.entity.SysUser;
import com.edoc.system.mapper.SysMenuMapper;
import com.edoc.system.mapper.SysUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitService implements CommandLineRunner {

    private final SysUserMapper userMapper;
    private final SysMenuMapper menuMapper;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbc;

    @Override
    public void run(String... args) {
        initAdminUser();
        initMenus();
    }

    private void initAdminUser() {
        if (userMapper.selectCount(null) == 0) {
            SysUser admin = new SysUser();
            admin.setId("a0000000-0000-0000-0000-000000000001");
            admin.setUsername("admin");
            admin.setPassword(passwordEncoder.encode("admin123"));
            admin.setNickname("系统管理员");
            admin.setIsAdmin(true);
            admin.setStatus(1);
            userMapper.insert(admin);
            log.info("初始化管理员用户: admin/admin123");
        }
    }

    private void initMenus() {
        // 强制刷新菜单数据
        jdbc.execute("DELETE FROM sys_role_menu");
        jdbc.execute("DELETE FROM sys_menu");
        {
            Object[][] menus = {
                // 腾讯文档风格菜单
                {"m05", null, "最近", "menu", "/recent", "recent/index", "Clock", "file:recent", 0},
                {"m02", null, "我的空间", "menu", "/space/mine", "file/index", "Folder", "file:mine", 10},
                {"m06", null, "与我共享", "menu", "/shared", "shared/index", "Share", "file:shared", 20},
                {"m07", null, "团队空间", "menu", "/space/team", null, "OfficeBuilding", "file:team", 30},
                {"m0202", null, "回收站", "menu", "/trash", "trash/index", "Delete", "file:trash", 40},
                // 系统管理(不变)
                {"m01", null, "系统管理", "menu", "/system", null, "Setting", null, 900},
                {"m0101", "m01", "用户管理", "menu", "/system/user", "system/user/index", "User", "system:user:list", 1},
                {"m010101", "m0101", "新增用户", "button", null, null, null, "system:user:add", 1},
                {"m010102", "m0101", "编辑用户", "button", null, null, null, "system:user:edit", 2},
                {"m010103", "m0101", "删除用户", "button", null, null, null, "system:user:delete", 3},
                {"m0102", "m01", "角色管理", "menu", "/system/role", "system/role/index", "UserFilled", "system:role:list", 2},
                {"m010201", "m0102", "新增角色", "button", null, null, null, "system:role:add", 1},
                {"m010202", "m0102", "编辑角色", "button", null, null, null, "system:role:edit", 2},
                {"m010203", "m0102", "删除角色", "button", null, null, null, "system:role:delete", 3},
                {"m010204", "m0102", "分配权限", "button", null, null, null, "system:role:assign", 4},
                {"m0103", "m01", "部门管理", "menu", "/system/dept", "system/dept/index", "OfficeBuilding", "system:dept:list", 3},
                {"m010301", "m0103", "新增部门", "button", null, null, null, "system:dept:add", 1},
                {"m010302", "m0103", "编辑部门", "button", null, null, null, "system:dept:edit", 2},
                {"m010303", "m0103", "删除部门", "button", null, null, null, "system:dept:delete", 3},
                {"m0104", "m01", "菜单管理", "menu", "/system/menu", "system/menu/index", "Menu", "system:menu:list", 4},
                {"m010401", "m0104", "新增菜单", "button", null, null, null, "system:menu:add", 1},
                {"m010402", "m0104", "编辑菜单", "button", null, null, null, "system:menu:edit", 2},
                {"m010403", "m0104", "删除菜单", "button", null, null, null, "system:menu:delete", 3},
                {"m0105", "m01", "操作日志", "menu", "/system/log", "system/log/index", "Document", "system:log:list", 5},
            };

            for (Object[] m : menus) {
                jdbc.update(
                    "INSERT INTO sys_menu (id, parent_id, name, type, path, component, icon, permission_code, sort) VALUES (?,?,?,?,?,?,?,?,?)",
                    m[0], m[1], m[2], m[3], m[4], m[5], m[6], m[7], m[8]
                );
            }
            log.info("初始化菜单数据: {} 条", menus.length);
        }
    }
}
