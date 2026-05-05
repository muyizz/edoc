package com.edoc.system.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.edoc.system.entity.SysMenu;
import com.edoc.system.mapper.SysMenuMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SysMenuService extends ServiceImpl<SysMenuMapper, SysMenu> {

    public List<SysMenu> tree() {
        return buildTree(list());
    }

    private List<SysMenu> buildTree(List<SysMenu> all) {
        return all.stream()
                .filter(m -> m.getParentId() == null || m.getParentId().isEmpty())
                .peek(m -> m.setChildren(getChildren(m, all)))
                .toList();
    }

    private List<SysMenu> getChildren(SysMenu parent, List<SysMenu> all) {
        return all.stream()
                .filter(m -> parent.getId().equals(m.getParentId()))
                .peek(m -> m.setChildren(getChildren(m, all)))
                .toList();
    }
}
