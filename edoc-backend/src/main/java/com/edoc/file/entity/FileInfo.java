package com.edoc.file.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("file_info")
public class FileInfo {
    @TableId(type = IdType.ASSIGN_UUID)
    private String id;
    private String name;
    private String parentId;
    private Integer type;          // 1=文件 2=文件夹
    private String mimeType;
    private Long size;
    private String storagePath;
    private String ext;
    private String md5;
    private Boolean isStarred;
    private String spaceType;      // personal / team
    private String deptId;
    private String createdBy;
    private String updatedBy;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
    private LocalDateTime lastAccessedAt;
    private LocalDateTime deletedAt;

    @TableField(exist = false)
    private String creatorName;
}
