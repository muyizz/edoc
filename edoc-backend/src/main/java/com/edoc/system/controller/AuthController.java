package com.edoc.system.controller;

import com.edoc.common.config.LoginUser;
import com.edoc.common.dto.Result;
import com.edoc.common.util.JwtUtil;
import com.edoc.system.entity.SysDept;
import com.edoc.system.entity.SysMenu;
import com.edoc.system.entity.SysUser;
import com.edoc.system.mapper.SysDeptMapper;
import com.edoc.system.mapper.SysMenuMapper;
import com.edoc.system.service.SysUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtUtil jwtUtil;
    private final SysUserService userService;
    private final SysMenuMapper menuMapper;
    private final SysDeptMapper deptMapper;

    @PostMapping("/login")
    public Result<Map<String, Object>> login(@RequestBody Map<String, String> body) {
        String username = body.get("username");
        String password = body.get("password");
        Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(username, password));
        LoginUser loginUser = (LoginUser) auth.getPrincipal();
        String token = jwtUtil.generateToken(loginUser.getUserId(), username, Map.of());
        Map<String, Object> result = new HashMap<>();
        result.put("token", token);
        result.put("expiresIn", 86400);
        return Result.ok(result);
    }

    @PostMapping("/logout")
    public Result<Void> logout() {
        SecurityContextHolder.clearContext();
        return Result.ok();
    }

    @GetMapping("/user-info")
    public Result<Map<String, Object>> userInfo() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        LoginUser loginUser = (LoginUser) auth.getPrincipal();
        SysUser user = loginUser.getUser();
        user.setPassword(null);
        Map<String, Object> data = new HashMap<>();
        data.put("user", user);
        data.put("permissions", loginUser.getPermissions());

        List<SysMenu> menus;
        if (Boolean.TRUE.equals(user.getIsAdmin())) {
            menus = menuMapper.selectList(null);
        } else {
            menus = menuMapper.getMenusByUserId(user.getId());
        }

        // 动态注入团队空间子菜单（用户所属部门）
        List<SysDept> userDepts = new ArrayList<>();
        if (user.getDeptId() != null) {
            SysDept dept = deptMapper.selectById(user.getDeptId());
            if (dept != null) userDepts.add(dept);
        }
        // 管理员可以看到所有部门
        if (Boolean.TRUE.equals(user.getIsAdmin())) {
            userDepts = deptMapper.selectList(null);
        }
        for (SysDept dept : userDepts) {
            SysMenu teamChild = new SysMenu();
            teamChild.setId("team-" + dept.getId());
            teamChild.setParentId("m07");  // 挂在"团队空间"下
            teamChild.setName(dept.getName());
            teamChild.setType("menu");
            teamChild.setPath("/space/team/" + dept.getId());
            teamChild.setComponent("file/index");
            teamChild.setSort(1);
            menus.add(teamChild);
        }

        data.put("menus", menus);
        return Result.ok(data);
    }

    @PutMapping("/password")
    public Result<Void> changePassword(@RequestBody Map<String, String> body) {
        LoginUser loginUser = (LoginUser) SecurityContextHolder.getContext()
                .getAuthentication().getPrincipal();
        userService.changePassword(loginUser.getUserId(),
                body.get("oldPassword"), body.get("newPassword"));
        return Result.ok();
    }
}
