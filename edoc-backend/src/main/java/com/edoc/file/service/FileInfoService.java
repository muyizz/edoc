package com.edoc.file.service;

import cn.hutool.core.lang.UUID;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.edoc.common.dto.PageResult;
import com.edoc.common.exception.BusinessException;
import com.edoc.common.util.FileUtil;
import com.edoc.file.entity.FileCollaborator;
import com.edoc.file.entity.FileInfo;
import com.edoc.file.entity.FileRecent;
import com.edoc.file.entity.FileShare;
import com.edoc.file.mapper.FileCollaboratorMapper;
import com.edoc.file.mapper.FileInfoMapper;
import com.edoc.file.mapper.FileRecentMapper;
import com.edoc.file.mapper.FileShareMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class FileInfoService extends ServiceImpl<FileInfoMapper, FileInfo> {

    private final FileUtil fileUtil;
    public FileUtil getFileUtil() { return fileUtil; }
    private final FileShareMapper shareMapper;
    private final FileCollaboratorMapper collaboratorMapper;
    private final FileRecentMapper recentMapper;

    // ===== 我的空间 =====
    public PageResult<FileInfo> page(int page, int size, String parentId, String keyword,
                                      String spaceType, String userId) {
        LambdaQueryWrapper<FileInfo> w = new LambdaQueryWrapper<>();
        w.isNull(FileInfo::getDeletedAt);
        w.eq(FileInfo::getCreatedBy, userId);
        w.eq(StringUtils.hasText(spaceType), FileInfo::getSpaceType, spaceType);
        if (StringUtils.hasText(parentId)) {
            w.eq(FileInfo::getParentId, parentId);
        } else {
            w.isNull(FileInfo::getParentId);
        }
        if (StringUtils.hasText(keyword)) {
            w.like(FileInfo::getName, keyword);
        }
        w.orderByAsc(FileInfo::getType).orderByDesc(FileInfo::getUpdatedAt);
        return PageResult.of(page(new Page<>(page, size), w));
    }

    // ===== 与我共享 =====
    public PageResult<FileInfo> sharedWithMe(int page, int size, String userId) {
        // 通过协作者表找到共享给自己的文件ID
        List<String> fileIds = collaboratorMapper.selectList(
                new LambdaQueryWrapper<FileCollaborator>()
                        .eq(FileCollaborator::getUserId, userId)
                        .ne(FileCollaborator::getPermission, "owner"))
                .stream().map(FileCollaborator::getFileId).toList();

        if (fileIds.isEmpty()) {
            return new PageResult<>(0, page, size, List.of());
        }

        LambdaQueryWrapper<FileInfo> w = new LambdaQueryWrapper<>();
        w.in(FileInfo::getId, fileIds);
        w.isNull(FileInfo::getDeletedAt);
        w.orderByDesc(FileInfo::getUpdatedAt);
        Page<FileInfo> result = page(new Page<>(page, size), w);
        // 附加协作者信息
        result.getRecords().forEach(f -> f.setCreatorName(
                collaboratorMapper.selectList(
                        new LambdaQueryWrapper<FileCollaborator>()
                                .eq(FileCollaborator::getFileId, f.getId()))
                        .stream().map(c -> c.getUserId() + ":" + c.getPermission()).toList().toString()
        ));
        return PageResult.of(result);
    }

    // ===== 最近访问 =====
    public List<FileInfo> recent(String userId) {
        List<String> fileIds = recentMapper.selectList(
                new LambdaQueryWrapper<FileRecent>()
                        .eq(FileRecent::getUserId, userId)
                        .orderByDesc(FileRecent::getAccessedAt)
                        .last("LIMIT 50"))
                .stream().map(FileRecent::getFileId).toList();

        if (fileIds.isEmpty()) return List.of();

        return list(new LambdaQueryWrapper<FileInfo>()
                .in(FileInfo::getId, fileIds)
                .isNull(FileInfo::getDeletedAt));
    }

    private void touchRecent(String fileId, String userId) {
        FileRecent recent = recentMapper.selectOne(
                new LambdaQueryWrapper<FileRecent>()
                        .eq(FileRecent::getFileId, fileId)
                        .eq(FileRecent::getUserId, userId));
        if (recent != null) {
            recent.setAccessedAt(LocalDateTime.now());
            recentMapper.updateById(recent);
        } else {
            recent = new FileRecent();
            recent.setFileId(fileId);
            recent.setUserId(userId);
            recent.setAccessedAt(LocalDateTime.now());
            recentMapper.insert(recent);
        }
    }

    // ===== 团队空间 =====
    public PageResult<FileInfo> teamSpace(int page, int size, String deptId, String userId) {
        LambdaQueryWrapper<FileInfo> w = new LambdaQueryWrapper<>();
        w.isNull(FileInfo::getDeletedAt);
        w.eq(FileInfo::getDeptId, deptId);
        w.eq(FileInfo::getSpaceType, "team");
        w.orderByAsc(FileInfo::getType).orderByDesc(FileInfo::getUpdatedAt);
        return PageResult.of(page(new Page<>(page, size), w));
    }

    // ===== 上传/文件夹 =====
    @Transactional
    public FileInfo upload(MultipartFile file, String parentId, String spaceType, String deptId, String userId) throws Exception {
        String storagePath = fileUtil.store(file);

        FileInfo info = new FileInfo();
        info.setName(file.getOriginalFilename());
        info.setParentId(parentId);
        info.setType(1);
        info.setMimeType(file.getContentType());
        info.setSize(file.getSize());
        info.setStoragePath(storagePath);
        info.setExt(fileUtil.getExtension(file.getOriginalFilename()));
        info.setMd5(fileUtil.md5(file));
        info.setSpaceType(spaceType != null ? spaceType : "personal");
        info.setDeptId(deptId);
        info.setCreatedBy(userId);
        info.setUpdatedBy(userId);
        info.setLastAccessedAt(LocalDateTime.now());
        save(info);

        // 创建者自动成为 owner 协作者
        FileCollaborator owner = new FileCollaborator();
        owner.setFileId(info.getId());
        owner.setUserId(userId);
        owner.setPermission("owner");
        owner.setCreatedBy(userId);
        collaboratorMapper.insert(owner);

        // 缩略图
        String ext = info.getExt();
        if (ext != null && (ext.equals(".jpg") || ext.equals(".jpeg") || ext.equals(".png"))) {
            try { fileUtil.generateThumbnail(storagePath); } catch (Exception ignored) {}
        }
        return info;
    }

    @Transactional
    public FileInfo createFolder(String name, String parentId, String spaceType, String deptId, String userId) {
        FileInfo folder = new FileInfo();
        folder.setName(name);
        folder.setParentId(parentId);
        folder.setType(2);
        folder.setSpaceType(spaceType != null ? spaceType : "personal");
        folder.setDeptId(deptId);
        folder.setCreatedBy(userId);
        folder.setUpdatedBy(userId);
        save(folder);
        return folder;
    }

    // ===== 基础操作 =====
    @Transactional
    public void rename(String id, String newName, String userId) {
        FileInfo file = ensureFile(id);
        if (!canEdit(file, userId)) throw new BusinessException(403, "无编辑权限");
        file.setName(newName); file.setUpdatedBy(userId); updateById(file);
    }

    @Transactional
    public void move(String id, String targetParentId, String userId) {
        if (id.equals(targetParentId)) throw new BusinessException("不能移动到自身");
        FileInfo file = ensureFile(id);
        if (!canEdit(file, userId)) throw new BusinessException(403, "无编辑权限");
        file.setParentId(targetParentId); file.setUpdatedBy(userId); updateById(file);
    }

    @Transactional
    public void moveToTrash(String id, String userId) {
        FileInfo file = ensureFile(id);
        if (!canDelete(file, userId)) throw new BusinessException(403, "只有所有者可以删除");
        trashRecursive(id);
    }

    private void trashRecursive(String id) {
        FileInfo file = new FileInfo(); file.setId(id); file.setDeletedAt(LocalDateTime.now());
        updateById(file);
        FileInfo item = getById(id);
        if (item != null && item.getType() == 2) {
            lambdaQuery().eq(FileInfo::getParentId, id).list()
                    .forEach(child -> trashRecursive(child.getId()));
        }
    }

    @Transactional
    public void restore(String id, String userId) { restoreRecursive(id); }

    private void restoreRecursive(String id) {
        baseMapper.restoreById(id);
        lambdaQuery().isNotNull(FileInfo::getDeletedAt).eq(FileInfo::getParentId, id).list()
                .forEach(child -> restoreRecursive(child.getId()));
    }

    @Transactional
    public void permanentDelete(String id) throws Exception {
        FileInfo file = getById(id);
        if (file == null) return;
        fileUtil.delete(file.getStoragePath());
        removeById(id);
        if (file.getType() == 2) {
            lambdaQuery().eq(FileInfo::getParentId, id).list()
                    .forEach(child -> { try { permanentDelete(child.getId()); } catch (Exception ignored) {} });
        }
    }

    public List<FileInfo> getTrash(String userId) {
        return lambdaQuery().isNotNull(FileInfo::getDeletedAt)
                .eq(FileInfo::getCreatedBy, userId)
                .orderByDesc(FileInfo::getDeletedAt).list();
    }

    // ===== 预览/下载 (需认证) =====
    public ResponseEntity<byte[]> preview(String id) throws Exception {
        FileInfo file = ensureFile(id);
        touchRecent(id, file.getCreatedBy());
        Path path = fileUtil.resolve(file.getStoragePath());
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(
                fileUtil.getContentType(file.getExt()))).body(Files.readAllBytes(path));
    }

    public ResponseEntity<byte[]> download(String id) throws Exception {
        FileInfo file = ensureFile(id);
        touchRecent(id, file.getCreatedBy());
        Path path = fileUtil.resolve(file.getStoragePath());
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=\"" +
                        new String(file.getName().getBytes("UTF-8"), "ISO-8859-1") + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(Files.readAllBytes(path));
    }

    // ===== 免登录分享预览/下载 =====
    public ResponseEntity<byte[]> sharePreview(String shareCode) throws Exception {
        FileShare share = getShare(shareCode);
        FileInfo file = getById(share.getFileId());
        Path path = fileUtil.resolve(file.getStoragePath());
        return ResponseEntity.ok().contentType(MediaType.parseMediaType(
                fileUtil.getContentType(file.getExt()))).body(Files.readAllBytes(path));
    }

    public ResponseEntity<byte[]> shareDownload(String shareCode) throws Exception {
        FileShare share = getShare(shareCode);
        FileInfo file = getById(share.getFileId());
        Path path = fileUtil.resolve(file.getStoragePath());
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=\"" +
                        new String(file.getName().getBytes("UTF-8"), "ISO-8859-1") + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(Files.readAllBytes(path));
    }

    // ===== 分享 =====
    public FileShare createShare(String fileId, String password, int expireDays, String permission, String userId) {
        ensureFile(fileId);
        FileShare share = new FileShare();
        share.setFileId(fileId);
        share.setShareCode(UUID.fastUUID().toString().substring(0, 8));
        share.setPassword(password);
        share.setPermission(permission != null ? permission : "view");
        share.setExpireAt(LocalDateTime.now().plusDays(expireDays));
        share.setCreatedBy(userId);
        shareMapper.insert(share);
        return share;
    }

    public FileShare getShare(String code) {
        FileShare share = shareMapper.selectOne(
                new LambdaQueryWrapper<FileShare>().eq(FileShare::getShareCode, code));
        if (share == null) throw new BusinessException(404, "分享不存在或已失效");
        if (share.getExpireAt() != null && share.getExpireAt().isBefore(LocalDateTime.now())) {
            throw new BusinessException(410, "分享已过期");
        }
        return share;
    }

    // ===== 协作者管理 =====
    public List<FileCollaborator> getCollaborators(String fileId) {
        return collaboratorMapper.selectList(
                new LambdaQueryWrapper<FileCollaborator>().eq(FileCollaborator::getFileId, fileId));
    }

    @Transactional
    public void addCollaborator(String fileId, String targetUserId, String permission, String userId) {
        FileInfo file = ensureFile(fileId);
        // 只能 owner 添加协作者
        FileCollaborator self = getCollaborator(fileId, userId);
        if (self == null || !"owner".equals(self.getPermission())) {
            throw new BusinessException(403, "只有文件所有者可以添加协作者");
        }
        // 不能添加自己
        if (userId.equals(targetUserId)) throw new BusinessException("不能添加自己");
        // 防重复
        if (collaboratorMapper.selectCount(
                new LambdaQueryWrapper<FileCollaborator>()
                        .eq(FileCollaborator::getFileId, fileId)
                        .eq(FileCollaborator::getUserId, targetUserId)) > 0) {
            throw new BusinessException("该用户已是协作者");
        }
        FileCollaborator c = new FileCollaborator();
        c.setFileId(fileId);
        c.setUserId(targetUserId);
        c.setPermission(permission);
        c.setCreatedBy(userId);
        collaboratorMapper.insert(c);
    }

    @Transactional
    public void removeCollaborator(String fileId, String targetUserId, String userId) {
        FileCollaborator self = getCollaborator(fileId, userId);
        if (self == null || !"owner".equals(self.getPermission())) {
            throw new BusinessException(403, "只有文件所有者可以移除协作者");
        }
        collaboratorMapper.delete(
                new LambdaQueryWrapper<FileCollaborator>()
                        .eq(FileCollaborator::getFileId, fileId)
                        .eq(FileCollaborator::getUserId, targetUserId));
    }

    @Transactional
    public void updateCollaboratorPermission(String fileId, String targetUserId, String permission, String userId) {
        FileCollaborator self = getCollaborator(fileId, userId);
        if (self == null || !"owner".equals(self.getPermission())) {
            throw new BusinessException(403, "只有文件所有者可以修改协作者权限");
        }
        FileCollaborator target = getCollaborator(fileId, targetUserId);
        if (target == null) throw new BusinessException(404, "协作者不存在");
        target.setPermission(permission);
        collaboratorMapper.updateById(target);
    }

    public FileCollaborator getCollaborator(String fileId, String userId) {
        return collaboratorMapper.selectOne(
                new LambdaQueryWrapper<FileCollaborator>()
                        .eq(FileCollaborator::getFileId, fileId)
                        .eq(FileCollaborator::getUserId, userId));
    }

    private boolean canEdit(FileInfo file, String userId) {
        if (userId.equals(file.getCreatedBy())) return true;
        FileCollaborator c = getCollaborator(file.getId(), userId);
        return c != null && ("owner".equals(c.getPermission()) || "edit".equals(c.getPermission()));
    }

    private boolean canDelete(FileInfo file, String userId) {
        if (userId.equals(file.getCreatedBy())) return true;
        FileCollaborator c = getCollaborator(file.getId(), userId);
        return c != null && "owner".equals(c.getPermission());
    }

    private FileInfo ensureFile(String id) {
        FileInfo file = getById(id);
        if (file == null) throw new BusinessException(404, "文件不存在");
        return file;
    }

    // ===== 文档操作 =====
    public FileInfo getDoc(String id) {
        FileInfo doc = getById(id);
        if (doc != null) {
            touchRecent(id, doc.getCreatedBy());
        }
        return doc;
    }
}
