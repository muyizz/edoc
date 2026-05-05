package com.edoc.doc.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("doc_operation")
public class DocOperation {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String docId;
    private String userId;
    private String userName;
    private String opType;
    private Integer position;
    private String content;
    private Integer deleteLength;
    private Integer version;
    private LocalDateTime createdAt;
}
