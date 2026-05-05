package com.edoc.system.controller;

import com.edoc.common.dto.Result;
import com.edoc.system.entity.SysDept;
import com.edoc.system.service.SysDeptService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/depts")
@RequiredArgsConstructor
public class SysDeptController {

    private final SysDeptService deptService;

    @GetMapping("/tree")
    public Result<List<SysDept>> tree() {
        return Result.ok(deptService.tree());
    }

    @GetMapping
    public Result<List<SysDept>> list() {
        return Result.ok(deptService.list());
    }

    @PostMapping
    @PreAuthorize("hasAuthority('system:dept:add')")
    public Result<Void> create(@RequestBody SysDept dept) {
        deptService.save(dept);
        return Result.ok();
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('system:dept:edit')")
    public Result<Void> update(@PathVariable String id, @RequestBody SysDept dept) {
        dept.setId(id);
        deptService.updateById(dept);
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('system:dept:delete')")
    public Result<Void> delete(@PathVariable String id) {
        deptService.removeById(id);
        return Result.ok();
    }
}
