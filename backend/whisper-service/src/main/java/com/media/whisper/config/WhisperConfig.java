package com.media.whisper.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;

public class WhisperConfig {
    // constant for the whisper executable
    private final String whisperExecutable;
    // constant for the whisper model
    private final String modelPath;
    // setting the output path
    private final String outputPath;
    // static var for fileName
    public static String fileName;

    public WhisperConfig(String whisperExecutable, String modelPath, String outputPath) {
        this.whisperExecutable = whisperExecutable;
        this.modelPath = modelPath;
        this.outputPath = outputPath;
    }
    // making the command list for whisper cpp
    private List<String> getCommand(String audioPath){
        // getting the file name without extension
        fileName = Paths.get(audioPath)
                .getFileName()
                .toString();
        // removing the file extension
        fileName = fileName.substring(0, fileName.indexOf("."));
        // making the list of commands
        List<String> command = new ArrayList<>();
        // adding the executable path for the whisper
        command.add(whisperExecutable);
        // model path
        command.add("-m");
        command.add(modelPath);
        // adding file path
        command.add("-f");
        command.add(audioPath);
        // language
        command.add("-l");
        command.add("en");
        // don't print timestamp
        command.add("-nt");
        // adding the format of srt
        command.add("-osrt");
        // Saving the srt file to the path
        command.add("-of");
        command.add(outputPath + fileName);
        // returning the prepared commands
        return command;
    }
    // Transcribing wrapper
    public void transcribe(String audioPath) throws IOException, InterruptedException {
        // getting the command from the getCommand method
        List<String> command = getCommand(audioPath);
        // Building the process
        ProcessBuilder processBuilder = new ProcessBuilder(command);
        // starting the process
        Process process = processBuilder.start();
        int exitCode = process.waitFor();
        if(exitCode != 0){
            throw new RuntimeException("Whisper process failed with exit code: " + exitCode);
        }
    }
}
