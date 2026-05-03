package com.zhihuishiguang.service;

import lombok.extern.slf4j.Slf4j;
import net.coobird.thumbnailator.Thumbnails;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import jakarta.annotation.PostConstruct;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Slf4j
@Service
public class ImageCompressionService {

    @Value("${image.compression.quality:0.8}")
    private double quality;

    @Value("${image.compression.max-width:1024}")
    private int maxWidth;

    @Value("${image.compression.max-height:1024}")
    private int maxHeight;

    @Value("${spring.servlet.multipart.max-file-size:10MB}")
    private String maxFileSize;

    private Path uploadDir;
    private Path thumbnailDir;

    @PostConstruct
    public void init() throws IOException {
        String baseDir = System.getProperty("java.io.tmpdir") + "/zhihuishiguang";
        uploadDir = Paths.get(baseDir, "uploads");
        thumbnailDir = Paths.get(baseDir, "thumbnails");
        
        Files.createDirectories(uploadDir);
        Files.createDirectories(thumbnailDir);
        
        log.info("图片上传目录: {}", uploadDir);
        log.info("缩略图目录: {}", thumbnailDir);
    }

    public CompressedImage compressImage(MultipartFile file) throws IOException {
        log.info("开始压缩图片: {}, 原始大小: {} bytes", file.getOriginalFilename(), file.getSize());
        
        validateImage(file);
        
        String datePath = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
        String fileName = generateFileName(file.getOriginalFilename());
        String thumbnailName = "thumb_" + fileName;
        
        Path uploadPath = uploadDir.resolve(datePath);
        Path thumbnailPath = thumbnailDir.resolve(datePath);
        
        Files.createDirectories(uploadPath);
        Files.createDirectories(thumbnailPath);
        
        Path targetUploadPath = uploadPath.resolve(fileName);
        Path targetThumbnailPath = thumbnailPath.resolve(thumbnailName);
        
        ByteArrayOutputStream compressedOutputStream = new ByteArrayOutputStream();
        
        Thumbnails.of(file.getInputStream())
                .size(maxWidth, maxHeight)
                .outputQuality(quality)
                .outputFormat("JPEG")
                .toOutputStream(compressedOutputStream);
        
        byte[] compressedBytes = compressedOutputStream.toByteArray();
        log.info("压缩完成: {} bytes -> {} bytes", file.getSize(), compressedBytes.length);
        
        try (InputStream is = new ByteArrayInputStream(compressedBytes)) {
            Files.copy(is, targetUploadPath);
        }
        
        Thumbnails.of(new ByteArrayInputStream(compressedBytes))
                .size(300, 300)
                .outputQuality(0.7)
                .outputFormat("JPEG")
                .toFile(targetThumbnailPath.toFile());
        
        return new CompressedImage(
                targetUploadPath.toString(),
                targetThumbnailPath.toString(),
                file.getOriginalFilename(),
                fileName,
                file.getSize(),
                compressedBytes.length,
                "JPEG"
        );
    }

    public byte[] compressImageToBytes(MultipartFile file) throws IOException {
        validateImage(file);
        
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        
        Thumbnails.of(file.getInputStream())
                .size(maxWidth, maxHeight)
                .outputQuality(quality)
                .outputFormat("JPEG")
                .toOutputStream(outputStream);
        
        return outputStream.toByteArray();
    }

    public byte[] compressImageToBytes(InputStream inputStream, String originalName) throws IOException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        
        Thumbnails.of(inputStream)
                .size(maxWidth, maxHeight)
                .outputQuality(quality)
                .outputFormat("JPEG")
                .toOutputStream(outputStream);
        
        return outputStream.toByteArray();
    }

    public InputStream compressImageToInputStream(MultipartFile file) throws IOException {
        byte[] compressedBytes = compressImageToBytes(file);
        return new ByteArrayInputStream(compressedBytes);
    }

    public byte[] createThumbnail(byte[] imageBytes, int width, int height) throws IOException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        
        Thumbnails.of(new ByteArrayInputStream(imageBytes))
                .size(width, height)
                .outputQuality(0.7)
                .outputFormat("JPEG")
                .toOutputStream(outputStream);
        
        return outputStream.toByteArray();
    }

    private void validateImage(MultipartFile file) throws IOException {
        if (file.isEmpty()) {
            throw new IOException("上传的文件为空");
        }
        
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new IOException("上传的文件不是图片类型");
        }
        
        String[] allowedTypes = {"image/jpeg", "image/jpg", "image/png", "image/gif", "image/webp"};
        boolean isValidType = false;
        for (String allowedType : allowedTypes) {
            if (allowedType.equals(contentType)) {
                isValidType = true;
                break;
            }
        }
        
        if (!isValidType) {
            throw new IOException("不支持的图片格式: " + contentType);
        }
    }

    private String generateFileName(String originalName) {
        String extension = "jpg";
        if (originalName != null && originalName.contains(".")) {
            extension = originalName.substring(originalName.lastIndexOf(".") + 1);
        }
        
        return UUID.randomUUID().toString() + "." + extension.toLowerCase();
    }

    public Path getUploadDir() {
        return uploadDir;
    }

    public Path getThumbnailDir() {
        return thumbnailDir;
    }

    public static class CompressedImage {
        private final String originalPath;
        private final String thumbnailPath;
        private final String originalName;
        private final String fileName;
        private final long originalSize;
        private final long compressedSize;
        private final String format;

        public CompressedImage(String originalPath, String thumbnailPath, String originalName, 
                               String fileName, long originalSize, long compressedSize, String format) {
            this.originalPath = originalPath;
            this.thumbnailPath = thumbnailPath;
            this.originalName = originalName;
            this.fileName = fileName;
            this.originalSize = originalSize;
            this.compressedSize = compressedSize;
            this.format = format;
        }

        public String getOriginalPath() {
            return originalPath;
        }

        public String getThumbnailPath() {
            return thumbnailPath;
        }

        public String getOriginalName() {
            return originalName;
        }

        public String getFileName() {
            return fileName;
        }

        public long getOriginalSize() {
            return originalSize;
        }

        public long getCompressedSize() {
            return compressedSize;
        }

        public String getFormat() {
            return format;
        }

        public double getCompressionRatio() {
            return (double) compressedSize / originalSize;
        }
    }
}
