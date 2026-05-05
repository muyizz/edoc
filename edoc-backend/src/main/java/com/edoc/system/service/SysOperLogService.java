package com.edoc.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.edoc.common.dto.PageResult;
import com.edoc.system.entity.SysOperLog;
import com.edoc.system.mapper.SysOperLogMapper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class SysOperLogService extends ServiceImpl<SysOperLogMapper, SysOperLog> {

    @Async
    public void log(SysOperLog log) {
        save(log);
    }

    public PageResult<SysOperLog> page(int page, int size, String keyword, String username) {
        LambdaQueryWrapper<SysOperLog> w = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(username)) {
            w.eq(SysOperLog::getUsername, username);
        }
        if (StringUtils.hasText(keyword)) {
            w.like(SysOperLog::getAction, keyword);
        }
        w.orderByDesc(SysOperLog::getCreatedAt);
        return PageResult.of(page(new Page<>(page, size), w));
    }
}
