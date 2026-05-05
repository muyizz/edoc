package com.edoc.system.controller;

import com.edoc.common.dto.PageResult;
import com.edoc.common.dto.Result;
import com.edoc.system.service.SysOperLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/logs")
@RequiredArgsConstructor
public class SysOperLogController {

    private final SysOperLogService logService;

    @GetMapping
    @PreAuthorize("hasAuthority('system:log:list')")
    public Result<PageResult<?>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "15") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String username) {
        return Result.ok(logService.page(page, size, keyword, username));
    }
}
