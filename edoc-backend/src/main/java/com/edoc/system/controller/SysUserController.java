package com.edoc.system.controller;

import com.edoc.common.dto.PageResult;
import com.edoc.common.dto.Result;
import com.edoc.system.entity.SysUser;
import com.edoc.system.service.SysUserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class SysUserController {

    private final SysUserService userService;

    @GetMapping
    @PreAuthorize("hasAuthority('system:user:list')")
    public Result<PageResult<SysUser>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String deptId) {
        return Result.ok(userService.page(page, size, keyword, deptId));
    }

    @GetMapping("/{id}")
    public Result<SysUser> get(@PathVariable String id) {
        SysUser user = userService.getById(id);
        user.setPassword(null);
        return Result.ok(user);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('system:user:add')")
    public Result<Void> create(@RequestBody SysUser user) {
        userService.create(user);
        return Result.ok();
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('system:user:edit')")
    public Result<Void> update(@PathVariable String id, @RequestBody SysUser user) {
        user.setId(id);
        userService.updateUser(user);
        return Result.ok();
    }

    @GetMapping("/search")
    public Result<java.util.List<SysUser>> search(@RequestParam String keyword) {
        return Result.ok(userService.search(keyword));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('system:user:delete')")
    public Result<Void> delete(@PathVariable String id) {
        SysUser user = userService.getById(id);
        user.setStatus(0);
        userService.updateById(user);
        return Result.ok();
    }
}
