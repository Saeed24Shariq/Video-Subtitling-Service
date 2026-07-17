package com.media.ffmpeg.service;

import com.media.ffmpeg.config.FFmpegConfig;
import com.media.ffmpeg.dto.ProgressMessage;
import com.media.ffmpeg.grpc.FFmpegGrpcClientService;
import com.media.proto.TranscribeResponse;
import io.github.resilience4j.bulkhead.annotation.Bulkhead;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import java.util.concurrent.CompletableFuture;

@Service
public class FFmpegService {
    // attribute for audio output file path
    @Value("${ffmpeg.audioOutputPath}")
    private String audioOutputPath;
    // attribute for video output file path
    @Value("${ffmpeg.videoOutputPath}")
    private String videoOutputPath;
    // FFmpeg config dependency
    private FFmpegConfig config;
    // Simple Message Template websockets
    private SimpMessagingTemplate messagingTemplate;
    public FFmpegService(FFmpegConfig config, SimpMessagingTemplate messagingTemplate) {
        this.config =  config;
        this.messagingTemplate = messagingTemplate;
    }
    // adding the subtitle to the file
    @Bulkhead(name = "embedSubtitle", fallbackMethod = "fallback")
    public CompletableFuture<Void> addSubtitle(String filePath) throws Exception {
        return CompletableFuture.runAsync( () -> {
            try{
                // sending the progress to the websocket connection
                messagingTemplate.convertAndSend(
                        "/topic/ffmpeg",
                        new ProgressMessage(
                                "Extracting the Audio.....",
                                30,
                                null
                        )
                );
                // extracting the audio from the media file....
                config.extractAudio(filePath);
                // sending the progress to the websocket connection
                messagingTemplate.convertAndSend(
                        "/topic/ffmpeg",
                        new ProgressMessage(
                                "Transcribing the Audio...",
                                50,
                                null
                        )
                );
                // sending the progress to the websocket connection
                messagingTemplate.convertAndSend(
                        "/topic/ffmpeg",
                        new ProgressMessage(
                                "adding the subtitle file to the media....",
                                70,
                                null
                        )
                );
                // getting the response from the grpc service
                System.out.println("" + this.audioOutputPath);
                TranscribeResponse response = FFmpegGrpcClientService.transcribeRequest(
                        this.audioOutputPath
                );

                // adding the subtitle file to the media.....
                config.embedSubtitle(
                        filePath,
                        response.getTranscodedTextFilePath()
                );
                // sending the progress to the websocket connection
                messagingTemplate.convertAndSend(
                        "/topic/ffmpeg",
                        new ProgressMessage(
                                "Completed successfully.....",
                                100,
                                this.videoOutputPath +  FFmpegConfig.fileName
                        )
                );
            }
            catch (Exception e){
                throw new RuntimeException(e);
            }
        });
    }
    // fallback methods
    public CompletableFuture<String> fallback(
            String filePath,
            Throwable throwable
    ){
        return  CompletableFuture.completedFuture("Thread pool is full. Please try again later.");
    }
}
