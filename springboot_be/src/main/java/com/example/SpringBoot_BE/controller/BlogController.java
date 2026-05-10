package com.example.SpringBoot_BE.controller;

import com.example.SpringBoot_BE.dto.request.blog.BlogRequest;
import com.example.SpringBoot_BE.dto.response.blog.BlogResponse;
import com.example.SpringBoot_BE.service.BlogService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.io.IOException;

@RestController
@RequestMapping("/api/blogs")
@RequiredArgsConstructor
public class BlogController {

    private final BlogService blogService;

    // 📖 GET all blogs (public)
    @GetMapping
    public ResponseEntity<Page<BlogResponse>> getAllBlogs(@RequestParam(required = false) String keyword, Pageable pageable) {
        return ResponseEntity.ok(blogService.getAllBlogs(keyword, pageable));
    }

    // 📰 GET blog by slug (public)
    @GetMapping("/{slug}")
    public ResponseEntity<BlogResponse> getBlogBySlug(@PathVariable String slug) {
        return ResponseEntity.ok(blogService.getBySlug(slug));
    }

    // ✏️ CREATE a new blog post (ADMIN/EMPLOYEE only)
    @PostMapping(consumes = "multipart/form-data")
    @PreAuthorize("hasAnyAuthority('ADMIN','EMPLOYEE')")
    public ResponseEntity<BlogResponse> createBlog(@RequestPart("blog") BlogRequest blogRequest,
                                                   @RequestPart(value = "file", required = false) MultipartFile file) throws IOException {
        BlogResponse response = blogService.createBlog(blogRequest, file);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // ♻️ UPDATE a blog post (ADMIN/EMPLOYEE only)
    @PutMapping(value = "/{id}", consumes = "multipart/form-data")
    @PreAuthorize("hasAnyAuthority('ADMIN','EMPLOYEE')")
    public ResponseEntity<BlogResponse> updateBlog(@PathVariable String id,
                                                   @RequestPart("blog") BlogRequest blogRequest,
                                                   @RequestPart(value = "file", required = false) MultipartFile file) throws IOException {
        BlogResponse response = blogService.updateBlog(id, blogRequest, file);
        return ResponseEntity.ok(response);
    }

    // 🗑️ DELETE a blog post (ADMIN/EMPLOYEE only)
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('ADMIN','EMPLOYEE')")
    public ResponseEntity<Void> deleteBlog(@PathVariable String id) {
        blogService.deleteBlog(id);
        return ResponseEntity.noContent().build();
    }
}
