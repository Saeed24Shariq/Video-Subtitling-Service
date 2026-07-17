package com.media.ffmpeg.controller;

import com.media.ffmpeg.dto.MediaRequestDto;
import com.media.ffmpeg.dto.MediaResponseDto;
import com.media.ffmpeg.service.FFmpegService;
import com.media.ffmpeg.util.Status;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@RestController
@RequestMapping("/api/v1/ffmpeg")
public class FFmpegController {
    @Value("${ffmpeg.videoOutputPath}")
    private String videoOutputPath;
    private final FFmpegService ffmpegService;

    public FFmpegController(FFmpegService ffmpegService) {
        this.ffmpegService = ffmpegService;
    }

    @PostMapping("/addSubtitle")
    public ResponseEntity<MediaResponseDto> addSubtitle(
            @RequestBody MediaRequestDto mediaRequestDto
    ) throws Exception {
        ffmpegService.addSubtitle(mediaRequestDto.getFileName());
        return ResponseEntity
                .ok(
                        new MediaResponseDto(
                            mediaRequestDto.getFileName(),
                            "Subtitling Request Sent.....",
                            Status.COMPLETED
                        )
                );
    }

    @PostMapping("/upload")
    public ResponseEntity<?> uploadFile(
            @RequestParam("file") MultipartFile file
    ) {
        try {
            if (file.isEmpty()) {
                return ResponseEntity.badRequest().body(new MediaResponseDto(null, "Uploaded file is empty", Status.FAILED));
            }
            
            String originalFilename = file.getOriginalFilename();
            if (originalFilename == null || originalFilename.isEmpty()) {
                originalFilename = "temp_video_" + System.currentTimeMillis() + ".mp4";
            } else {
                // Strip path prefix if any (some browsers send full path)
                originalFilename = Paths.get(originalFilename).getFileName().toString();
            }
            
            String inputDir = "./../output/input/";
            Path inputDirPath = Paths.get(inputDir);
            Files.createDirectories(inputDirPath);
            Path targetPath = inputDirPath.resolve(originalFilename);
            
            // Delete if exists first to avoid file copy locks
            Files.deleteIfExists(targetPath);
            Files.copy(file.getInputStream(), targetPath, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            
            return ResponseEntity.ok(
                new MediaResponseDto(
                    targetPath.toAbsolutePath().toString(),
                    "File uploaded successfully",
                    Status.COMPLETED
                )
            );
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(500).body(
                new MediaResponseDto(
                    null,
                    "Upload failed: " + e.getMessage(),
                    Status.FAILED
                )
            );
        }
    }

    @GetMapping("/videos")
    public ResponseEntity<List<String>> listVideos() throws IOException {
        Path videoDirPath = Paths.get(videoOutputPath);
        if (!Files.exists(videoDirPath)) {
            return ResponseEntity.ok(new ArrayList<>());
        }
        try (Stream<Path> stream = Files.list(videoDirPath)) {
            List<String> files = stream
                    .filter(file -> !Files.isDirectory(file))
                    .map(Path::getFileName)
                    .map(Path::toString)
                    .collect(Collectors.toList());
            return ResponseEntity.ok(files);
        }
    }

    @GetMapping("/videos/{fileName:.+}")
    public ResponseEntity<Resource> downloadVideo(@PathVariable String fileName) throws IOException {
        Path videoDirPath = Paths.get(videoOutputPath);
        Path filePath = videoDirPath.resolve(fileName).normalize();
        if (!Files.exists(filePath)) {
            return ResponseEntity.notFound().build();
        }
        Resource resource = new UrlResource(filePath.toUri());
        
        String contentType = Files.probeContentType(filePath);
        if (contentType == null) {
            contentType = "video/mp4"; // fallback
        }
        
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + resource.getFilename() + "\"")
                .body(resource);
    }
}
