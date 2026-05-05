package com.edoc.doc.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.edoc.common.dto.PageResult;
import com.edoc.common.exception.BusinessException;
import com.edoc.doc.entity.DocInfo;
import com.edoc.doc.entity.DocOperation;
import com.edoc.doc.entity.DocSnapshot;
import com.edoc.doc.mapper.DocInfoMapper;
import com.edoc.doc.mapper.DocOperationMapper;
import com.edoc.doc.mapper.DocSnapshotMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class DocService extends ServiceImpl<DocInfoMapper, DocInfo> {

    private final DocOperationMapper operationMapper;
    private final DocSnapshotMapper snapshotMapper;

    public PageResult<DocInfo> page(int page, int size, String userId, String keyword) {
        LambdaQueryWrapper<DocInfo> w = new LambdaQueryWrapper<>();
        w.isNull(DocInfo::getDeletedAt);
        w.eq(DocInfo::getCreatedBy, userId);
        if (keyword != null && !keyword.isEmpty()) {
            w.like(DocInfo::getTitle, keyword);
        }
        w.orderByDesc(DocInfo::getUpdatedAt);
        return PageResult.of(page(new Page<>(page, size), w));
    }

    @Transactional
    public DocInfo create(String title, String content, String userId) {
        DocInfo doc = new DocInfo();
        doc.setTitle(title != null ? title : "未命名文档");
        doc.setContent(content != null ? content : "");
        doc.setVersion(1);
        doc.setStatus(1);
        doc.setCreatedBy(userId);
        doc.setUpdatedBy(userId);
        save(doc);
        return doc;
    }

    @Transactional
    public void update(String id, String title, String userId) {
        DocInfo doc = getById(id);
        if (doc == null) throw new BusinessException(404, "文档不存在");
        if (title != null) doc.setTitle(title);
        doc.setUpdatedBy(userId);
        updateById(doc);
    }

    @Transactional
    public void delete(String id) {
        DocInfo doc = new DocInfo();
        doc.setId(id);
        doc.setDeletedAt(LocalDateTime.now());
        updateById(doc);
    }

    // ===== 版本历史 =====

    public List<DocSnapshot> getVersions(String docId) {
        return snapshotMapper.selectList(
                new LambdaQueryWrapper<DocSnapshot>()
                        .eq(DocSnapshot::getDocId, docId)
                        .orderByDesc(DocSnapshot::getVersion));
    }

    public DocSnapshot getSnapshot(String docId, int version) {
        return snapshotMapper.selectOne(
                new LambdaQueryWrapper<DocSnapshot>()
                        .eq(DocSnapshot::getDocId, docId)
                        .eq(DocSnapshot::getVersion, version));
    }

    // ===== 协同操作用 =====

    public DocOperation recordOperation(DocOperation op) {
        // 更新文档版本号
        DocInfo doc = getById(op.getDocId());
        op.setVersion(doc.getVersion());
        operationMapper.insert(op);

        // 更新文档版本
        doc.setVersion(doc.getVersion() + 1);
        doc.setUpdatedAt(LocalDateTime.now());
        updateById(doc);

        // 每10个操作生成快照
        if (doc.getVersion() % 10 == 0) {
            DocSnapshot snapshot = new DocSnapshot();
            snapshot.setDocId(op.getDocId());
            snapshot.setVersion(doc.getVersion());
            snapshot.setContent(doc.getContent());
            snapshot.setCreatedBy(op.getUserId());
            snapshotMapper.insert(snapshot);
        }
        return op;
    }

    public void updateContent(String docId, String content) {
        DocInfo doc = getById(docId);
        doc.setContent(content);
        doc.setUpdatedAt(LocalDateTime.now());
        updateById(doc);
    }
}
