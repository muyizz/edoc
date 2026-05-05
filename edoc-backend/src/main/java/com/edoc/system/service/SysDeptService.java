package com.edoc.system.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.edoc.system.entity.SysDept;
import com.edoc.system.mapper.SysDeptMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SysDeptService extends ServiceImpl<SysDeptMapper, SysDept> {

    public List<SysDept> tree() {
        return buildTree(list());
    }

    private List<SysDept> buildTree(List<SysDept> all) {
        return all.stream()
                .filter(d -> d.getParentId() == null || d.getParentId().isEmpty())
                .peek(d -> d.setChildren(getChildren(d, all)))
                .toList();
    }

    private List<SysDept> getChildren(SysDept parent, List<SysDept> all) {
        return all.stream()
                .filter(d -> parent.getId().equals(d.getParentId()))
                .peek(d -> d.setChildren(getChildren(d, all)))
                .toList();
    }
}
