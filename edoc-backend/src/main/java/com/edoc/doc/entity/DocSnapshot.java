package com.edoc.doc.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("doc_snapshot")
public class DocSnapshot {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String docId;
    private Integer version;
    private String content;
    private String createdBy;
    private LocalDateTime createdAt;
}
