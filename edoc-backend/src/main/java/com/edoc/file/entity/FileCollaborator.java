package com.edoc.file.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("file_collaborator")
public class FileCollaborator {
    @TableId(type = IdType.ASSIGN_UUID)
    private String id;
    private String fileId;
    private String userId;
    private String permission;     // owner/edit/comment/view
    private String createdBy;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(exist = false)
    private String userName;
    @TableField(exist = false)
    private String userAvatar;
}
