package com.media.whisper.grpc;

import com.media.proto.*;
import com.media.whisper.config.WhisperConfig;
import com.media.whisper.service.SpeechToTextService;
import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.server.service.GrpcService;
import org.springframework.beans.factory.annotation.Value;

@GrpcService
public class WhisperGrpcServerService extends MediaServiceGrpc.MediaServiceImplBase {
    @Value("${whisper.output}")
    private String outputPath;
    // making the dependency for the speech to text service
    private final SpeechToTextService speechToTextService;
    public WhisperGrpcServerService(SpeechToTextService speechToTextService) {
        this.speechToTextService = speechToTextService;
    }
    @Override
    public void transcribeFile(
            TranscribeRequest request,
            StreamObserver<TranscribeResponse> responseObserver
    ){
        try{
            // transcribing the audio
            speechToTextService.execute(request.getFilePath());
            // making the response when audio is transcribed successfully
            TranscribeResponse response = TranscribeResponse.newBuilder()
                    .setFilePath(request.getFilePath())
                    .setTranscodedTextFilePath(outputPath + WhisperConfig.fileName + ".srt")
                    .setStatus(Status.COMPLETED)
                    .setMessage("Media Transcribed successfully")
                    .build();
            // sending the response to the client
            responseObserver.onNext(response);
        }
        catch(Exception exp) {
            // making the response when error occurs
            TranscribeResponse response = TranscribeResponse.newBuilder()
                    .setFilePath(request.getFilePath())
                    .setTranscodedTextFilePath("")
                    .setStatus(Status.FAILED)
                    .setMessage("Failed to Transcribe the file....!")
                    .build();
            // sending the response to the client
            responseObserver.onNext(response);
        }
        responseObserver.onCompleted();
    }
}
