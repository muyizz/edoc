package com.edoc.file.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("file_recent")
public class FileRecent {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String fileId;
    private String userId;
    private LocalDateTime accessedAt;
}
