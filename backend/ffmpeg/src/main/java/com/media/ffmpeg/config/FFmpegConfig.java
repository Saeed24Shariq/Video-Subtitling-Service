package com.media.ffmpeg.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

@Configuration
public class FFmpegConfig {
    public static String fileName;
    @Value("${ffmpeg.audioOutputPath}")
    private String audioOutputPath;
    @Value("${ffmpeg.videoOutputPath}")
    private String videoOutputPath;
    // audio extraction
    // getAudioExtractCommands methods
    public List<String> getAudioExtractCommands(String filePath) {
        List<String> commands = new ArrayList<>();
        // attempting to get the file name from the file path
        fileName = Paths.get(filePath)
                .getFileName()
                .toString();
        fileName = fileName.substring(
                0,
                fileName.lastIndexOf(".")
        );
        // adding the wav extension to the file name
        fileName = fileName + ".wav";

        // adding the commands in the commands list
        commands.add("ffmpeg");
        // adding the input
        commands.add("-i");
        commands.add(filePath);
        // copying the audio stream without re-encoding
        commands.add("-vn");
        // setting the audio channel to 1
        commands.add("-ac");
        commands.add("1");
        // setting audio sample rate to 16 kHZ
        commands.add("-ar");
        commands.add("16000");
        // saving audio
        commands.add(this.audioOutputPath + fileName);
        return commands;
    }
    // extracting the audio from the media file
    public void extractAudio(String filePath) throws IOException,  InterruptedException {
        // making the directory of the output if not exist
        Path outputDir =  Paths.get(audioOutputPath);
        Files.createDirectories(outputDir);
        // making the process builder to execute commands on the bash
        ProcessBuilder processBuilder = new ProcessBuilder(getAudioExtractCommands(filePath));
        Process process = processBuilder.start();
        // waiting for the process to complete and getting the exit code
        // so that the confirmation that process executed successfully or not
        int exitCode = process.waitFor();
        if(exitCode != 0){
            throw new RuntimeException(
                    "ffmpeg execution failed with exit code:" + exitCode
            );
        }
    }

    // embedding the srt to the media file
    // getEmbedAudioCommands method
    public List<String> getEmbedAudioCommands(String filePath, String subtitlePath){
        fileName = fileName.substring(0, fileName.lastIndexOf("."));
        List<String> commands = new ArrayList<>();
        commands.add("ffmpeg");
        // input file path
        commands.add("-i");
        commands.add(filePath);
        // adding video filter for adding the subtitle
        commands.add("-vf");
        commands.add("subtitles=" +  subtitlePath);
        // adding the audio codec
        commands.add("-c:a");
        // making the copy
        commands.add("copy");
        // setting the output filePath
        commands.add(videoOutputPath + fileName + ".mp4");
        // returning the commands
        return commands;
    }
    // embedding the subtitle to the file
    public void embedSubtitle(String filePath, String subtitlePath) throws IOException, InterruptedException {
        // creating the output directories
        Path outputDir =  Paths.get(videoOutputPath);
        Files.createDirectories(outputDir);
        // making the process builder to execute commands on the bash
        ProcessBuilder processBuilder = new ProcessBuilder(getEmbedAudioCommands(filePath, subtitlePath));
        Process process = processBuilder.start();
        // waiting for the process to complete and getting the exit code
        // so that the confirmation that process executed successfully or not
        int exitCode = process.waitFor();
        if(exitCode != 0){
            throw new RuntimeException(
                    "ffmpeg execution failed with exit code:" + exitCode
            );
        }
    }
}
