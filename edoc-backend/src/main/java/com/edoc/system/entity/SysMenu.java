package com.edoc.system.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName("sys_menu")
public class SysMenu {
    @TableId(type = IdType.ASSIGN_UUID)
    private String id;
    private String parentId;
    private String name;
    private String type;          // menu / button
    private String path;
    private String component;
    private String icon;
    private String permissionCode;
    private Integer sort;
    private Integer status;
    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
    @TableField(exist = false)
    private List<SysMenu> children;
}
