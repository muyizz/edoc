package com.edoc.doc.controller;

import com.edoc.common.config.LoginUser;
import com.edoc.common.dto.PageResult;
import com.edoc.common.dto.Result;
import com.edoc.doc.entity.DocInfo;
import com.edoc.doc.entity.DocSnapshot;
import com.edoc.doc.service.DocService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/docs")
@RequiredArgsConstructor
public class DocController {

    private final DocService docService;

    private LoginUser currentUser() {
        return (LoginUser) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    @GetMapping
    public Result<PageResult<DocInfo>> list(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "15") int size,
            @RequestParam(required = false) String keyword) {
        return Result.ok(docService.page(page, size, currentUser().getUserId(), keyword));
    }

    @PostMapping
    public Result<DocInfo> create(@RequestBody Map<String, String> body) {
        DocInfo doc = docService.create(body.get("title"), body.get("content"), currentUser().getUserId());
        return Result.ok(doc);
    }

    @GetMapping("/{id}")
    public Result<DocInfo> get(@PathVariable String id) {
        return Result.ok(docService.getById(id));
    }

    @PutMapping("/{id}")
    public Result<Void> update(@PathVariable String id, @RequestBody Map<String, String> body) {
        if (body.containsKey("title")) {
            docService.update(id, body.get("title"), currentUser().getUserId());
        }
        if (body.containsKey("content")) {
            docService.updateContent(id, body.get("content"));
        }
        return Result.ok();
    }

    @PutMapping("/{id}/content")
    public Result<Void> saveContent(@PathVariable String id, @RequestBody Map<String, String> body) {
        docService.updateContent(id, body.get("content"));
        return Result.ok();
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable String id) {
        docService.delete(id);
        return Result.ok();
    }

    @GetMapping("/{id}/versions")
    public Result<List<DocSnapshot>> versions(@PathVariable String id) {
        return Result.ok(docService.getVersions(id));
    }

    @GetMapping("/{id}/snapshot/{version}")
    public Result<DocSnapshot> snapshot(@PathVariable String id, @PathVariable int version) {
        return Result.ok(docService.getSnapshot(id, version));
    }
}
