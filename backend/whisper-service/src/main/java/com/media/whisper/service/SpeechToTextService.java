package com.media.whisper.service;

import com.media.whisper.config.WhisperConfig;
import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;


@Service
public class SpeechToTextService {
    @Value("${whisper.cli}")
    private String whisperExecutable;
    @Value("${whisper.model}")
    private String model;
    @Value("${whisper.output}")
    private String outputPath;

    // executing commands
    public void execute(String filePath) throws IOException, InterruptedException {
        // making the output directory if not exist
        Path outputDir = Paths.get(outputPath);
        if (!Files.exists(outputDir)) {
            Files.createDirectories(outputDir);
        }
        // configuring the whisper wrapper
        WhisperConfig config = new WhisperConfig(whisperExecutable, model,  outputPath);
        // transcribing the wav file
        config.transcribe(filePath);
    }

    @PostConstruct
    public void init() {
        System.out.println("CLI = " + whisperExecutable);
        System.out.println("MODEL = " + model);
        System.out.println("OUTPUT = " + outputPath);
    }
}
