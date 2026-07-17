package com.media.ffmpeg.grpc;

import com.media.ffmpeg.config.FFmpegConfig;
import com.media.proto.MediaServiceGrpc;
import com.media.proto.Status;
import com.media.proto.TranscribeRequest;
import com.media.proto.TranscribeResponse;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;

public class FFmpegGrpcClientService {
    public static TranscribeResponse transcribeRequest(String filePath){
        // making the channel for request on the port 9091
        ManagedChannel channel = ManagedChannelBuilder
                .forAddress("localhost", 9091)
                .usePlaintext()
                .build();
        // making the stub for above channel
        MediaServiceGrpc.MediaServiceBlockingStub stub =
            MediaServiceGrpc.newBlockingStub(channel);
        System.out.println(filePath + FFmpegConfig.fileName);
        // making the request to the whisper service
        TranscribeRequest request = TranscribeRequest.newBuilder()
                .setFilePath(filePath + FFmpegConfig.fileName)
                .setStatus(Status.PENDING)
                .build();
        // transcribing the response
        TranscribeResponse response = stub.transcribeFile(request);
        channel.shutdown();
        return response;
    }
}
