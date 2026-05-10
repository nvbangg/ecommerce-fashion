package com.example.SpringBoot_BE.service;

import com.example.SpringBoot_BE.dto.request.blog.BlogRequest;
import com.example.SpringBoot_BE.dto.response.blog.BlogResponse;
import com.example.SpringBoot_BE.model.Blog;
import com.example.SpringBoot_BE.repository.BlogRepository;
import com.example.SpringBoot_BE.util.SlugGenerator;
import com.example.SpringBoot_BE.util.UploadImage;
import lombok.RequiredArgsConstructor;
import org.bson.types.ObjectId;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class BlogService {

    private final BlogRepository blogRepository;
    private final UploadImage uploadImage;
    private final SlugGenerator slugGenerator;

    // =====================================================
    // 🧱 Helper
    // =====================================================
    private String generateUniqueSlug(String title) {
        String base = slugGenerator.toSlug(title);
        String slug = base;
        int count = 1;
        while (blogRepository.existsBySlug(slug)) {
            slug = base + "-" + count++;
        }
        return slug;
    }

    private BlogResponse toResponse(Blog blog) {
        return BlogResponse.builder()
                .id(blog.getId().toHexString())
                .title(blog.getTitle())
                .slug(blog.getSlug())
                .content(blog.getContent())
                .thumbnail(blog.getThumbnail())
                .createdAt(blog.getCreatedAt())
                .build();
    }

    // =====================================================
    // ➕ Create
    // =====================================================
    public BlogResponse createBlog(BlogRequest req, MultipartFile file) throws IOException {
        String thumbnailUrl = req.getThumbnail();

        if (file != null && !file.isEmpty()) {
            thumbnailUrl = uploadImage.uploadImage(file);
        }

        Blog blog = Blog.builder()
                .title(req.getTitle())
                .content(req.getContent())
                .thumbnail(thumbnailUrl)
                .slug(generateUniqueSlug(req.getTitle()))
                .createdAt(LocalDateTime.now())
                .build();

        return toResponse(blogRepository.save(blog));
    }

    // =====================================================
    // ✏️ Update
    // =====================================================
    public BlogResponse updateBlog(String idHex, BlogRequest req, MultipartFile file) throws IOException {
        ObjectId id = new ObjectId(idHex);
        Blog blog = blogRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Blog not found"));

        String oldTitle = blog.getTitle();
        blog.setTitle(req.getTitle());
        blog.setContent(req.getContent());

        if (file != null && !file.isEmpty()) {
            blog.setThumbnail(uploadImage.uploadImage(file));
        } else if (req.getThumbnail() != null && !req.getThumbnail().isBlank()) {
            blog.setThumbnail(req.getThumbnail());
        }

        if (!Objects.equals(oldTitle, blog.getTitle())) {
            blog.setSlug(generateUniqueSlug(blog.getTitle()));
        }

        blog.setUpdatedAt(LocalDateTime.now());

        return toResponse(blogRepository.save(blog));
    }

    // =====================================================
    // ❌ Hard Delete
    // =====================================================
    public void deleteBlog(String idHex) {
        ObjectId id = new ObjectId(idHex);
        if (!blogRepository.existsById(id)) {
            throw new RuntimeException("Blog not found");
        }
        blogRepository.deleteById(id);
    }

    // =====================================================
    // 📃 Get All (sort DESC)
    // =====================================================
    public Page<BlogResponse> getAllBlogs(String keyword, Pageable pageable) {
        Page<Blog> page = (keyword != null && !keyword.isBlank())
                ? blogRepository.findByTitleContainingIgnoreCaseOrderByCreatedAtDesc(keyword, pageable)
                : blogRepository.findAllByOrderByCreatedAtDesc(pageable);

        return page.map(this::toResponse);
    }

    // =====================================================
    // 🔍 Get by ID / Slug
    // =====================================================
    public BlogResponse getBlogById(String idHex) {
        ObjectId id = new ObjectId(idHex);
        Blog blog = blogRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Blog not found"));
        return toResponse(blog);
    }

    public BlogResponse getBySlug(String slug) {
        Blog blog = blogRepository.findBySlug(slug)
                .orElseThrow(() -> new RuntimeException("Blog not found"));
        return toResponse(blog);
    }
}
