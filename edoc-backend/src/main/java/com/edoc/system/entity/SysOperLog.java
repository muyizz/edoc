package com.edoc.system.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("sys_oper_log")
public class SysOperLog {
    @TableId(type = IdType.ASSIGN_UUID)
    private String id;
    private String userId;
    private String username;
    private String module;
    private String action;
    private String target;
    private String params;
    private Integer result;        // 0=失败 1=成功
    private String errorMsg;
    private String ip;
    private String userAgent;
    private Long durationMs;
    private LocalDateTime createdAt;
}
