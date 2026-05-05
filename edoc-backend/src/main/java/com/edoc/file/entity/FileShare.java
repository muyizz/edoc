package com.edoc.file.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("file_share")
public class FileShare {
    @TableId(type = IdType.ASSIGN_UUID)
    private String id;
    private String fileId;
    private String shareCode;
    private String password;
    private String permission;
    private LocalDateTime expireAt;
    private String createdBy;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
