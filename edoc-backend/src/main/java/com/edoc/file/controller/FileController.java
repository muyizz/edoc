package com.edoc.file.controller;

import com.edoc.common.config.LoginUser;
import com.edoc.common.dto.PageResult;
import com.edoc.common.dto.Result;
import com.edoc.file.entity.FileCollaborator;
import com.edoc.file.entity.FileInfo;
import com.edoc.file.entity.FileShare;
import com.edoc.file.service.FileInfoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class FileController {

    private final FileInfoService fileService;

    private LoginUser currentUser() {
        return (LoginUser) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    private String uid() { return currentUser().getUserId(); }

    // ===== 我的空间 =====
    @GetMapping("/files")
    @PreAuthorize("hasAuthority('file:mine')")
    public Result<PageResult<FileInfo>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String parentId,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "personal") String spaceType) {
        return Result.ok(fileService.page(page, size, parentId, keyword, spaceType, uid()));
    }

    // ===== 最近访问 =====
    @GetMapping("/files/recent")
    @PreAuthorize("hasAuthority('file:recent')")
    public Result<List<FileInfo>> recent() {
        return Result.ok(fileService.recent(uid()));
    }

    // ===== 与我共享 =====
    @GetMapping("/files/shared-with-me")
    @PreAuthorize("hasAuthority('file:shared')")
    public Result<PageResult<FileInfo>> sharedWithMe(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return Result.ok(fileService.sharedWithMe(page, size, uid()));
    }

    // ===== 团队空间 =====
    @GetMapping("/files/team/{deptId}")
    @PreAuthorize("hasAuthority('file:team')")
    public Result<PageResult<FileInfo>> teamSpace(
            @PathVariable String deptId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        return Result.ok(fileService.teamSpace(page, size, deptId, uid()));
    }

    // ===== 上传/文件夹 =====
    @PostMapping("/files/upload")
    @PreAuthorize("hasAuthority('file:mine')")
    public Result<FileInfo> upload(@RequestParam MultipartFile file,
                                    @RequestParam(required = false) String parentId,
                                    @RequestParam(defaultValue = "personal") String spaceType,
                                    @RequestParam(required = false) String deptId) throws Exception {
        return Result.ok(fileService.upload(file, parentId, spaceType, deptId, uid()));
    }

    @PostMapping("/files/folder")
    @PreAuthorize("hasAuthority('file:mine')")
    public Result<FileInfo> createFolder(@RequestBody Map<String, String> body) {
        return Result.ok(fileService.createFolder(body.get("name"), body.get("parentId"),
                body.get("spaceType"), body.get("deptId"), uid()));
    }

    // ===== 基础操作 =====
    @GetMapping("/files/{id}")
    public Result<FileInfo> getFile(@PathVariable String id) {
        return Result.ok(fileService.getById(id));
    }

    @PutMapping("/files/{id}")
    @PreAuthorize("hasAuthority('file:mine')")
    public Result<Void> update(@PathVariable String id, @RequestBody Map<String, String> body) {
        if (body.containsKey("name")) fileService.rename(id, body.get("name"), uid());
        if (body.containsKey("parentId")) fileService.move(id, body.get("parentId"), uid());
        return Result.ok();
    }

    @DeleteMapping("/files/{id}")
    @PreAuthorize("hasAuthority('file:mine')")
    public Result<Void> moveToTrash(@PathVariable String id) {
        fileService.moveToTrash(id, uid());
        return Result.ok();
    }

    @PutMapping("/files/{id}/restore")
    public Result<Void> restore(@PathVariable String id) {
        fileService.restore(id, uid());
        return Result.ok();
    }

    @DeleteMapping("/files/{id}/permanent")
    public Result<Void> permanentDelete(@PathVariable String id) throws Exception {
        fileService.permanentDelete(id);
        return Result.ok();
    }

    @GetMapping("/files/{id}/preview")
    public ResponseEntity<byte[]> preview(@PathVariable String id) throws Exception {
        return fileService.preview(id);
    }

    @GetMapping("/files/{id}/download")
    public ResponseEntity<byte[]> download(@PathVariable String id) throws Exception {
        return fileService.download(id);
    }

    // ===== 回收站 =====
    @GetMapping("/trash")
    public Result<List<FileInfo>> trash() {
        return Result.ok(fileService.getTrash(uid()));
    }

    // ===== 分享 =====
    @PostMapping("/files/share")
    public Result<FileShare> createShare(@RequestBody Map<String, Object> body) {
        String fileId = (String) body.get("fileId");
        String password = (String) body.get("password");
        String permission = body.get("permission") != null ? (String) body.get("permission") : "view";
        int expireDays = body.get("expireDays") != null ? ((Number) body.get("expireDays")).intValue() : 7;
        return Result.ok(fileService.createShare(fileId, password, expireDays, permission, uid()));
    }

    @GetMapping("/share/{code}")
    public Result<Map<String, Object>> getShare(@PathVariable String code) {
        FileShare share = fileService.getShare(code);
        FileInfo file = fileService.getById(share.getFileId());
        return Result.ok(Map.of("share", share, "file", file));
    }

    @PostMapping("/share/{code}/verify")
    public Result<Map<String, Object>> verifyShare(@PathVariable String code, @RequestBody Map<String, String> body) {
        FileShare share = fileService.getShare(code);
        if (share.getPassword() != null && !share.getPassword().isEmpty()
                && !share.getPassword().equals(body.get("password"))) {
            return Result.error(403, "提取密码错误");
        }
        FileInfo file = fileService.getById(share.getFileId());
        return Result.ok(Map.of("file", file));
    }

    @GetMapping("/share/{code}/preview")
    public ResponseEntity<byte[]> sharePreview(@PathVariable String code) throws Exception {
        return fileService.sharePreview(code);
    }

    @GetMapping("/share/{code}/download")
    public ResponseEntity<byte[]> shareDownload(@PathVariable String code) throws Exception {
        return fileService.shareDownload(code);
    }

    // ===== 协作者管理 =====
    @GetMapping("/files/{id}/collaborators")
    public Result<List<FileCollaborator>> getCollaborators(@PathVariable String id) {
        return Result.ok(fileService.getCollaborators(id));
    }

    @PostMapping("/files/{id}/collaborators")
    public Result<Void> addCollaborator(@PathVariable String id, @RequestBody Map<String, String> body) {
        fileService.addCollaborator(id, body.get("userId"), body.get("permission"), uid());
        return Result.ok();
    }

    @DeleteMapping("/files/{id}/collaborators/{targetUserId}")
    public Result<Void> removeCollaborator(@PathVariable String id, @PathVariable String targetUserId) {
        fileService.removeCollaborator(id, targetUserId, uid());
        return Result.ok();
    }

    @PutMapping("/files/{id}/collaborators/{targetUserId}")
    public Result<Void> updateCollaborator(@PathVariable String id, @PathVariable String targetUserId,
                                            @RequestBody Map<String, String> body) {
        fileService.updateCollaboratorPermission(id, targetUserId, body.get("permission"), uid());
        return Result.ok();
    }
}
