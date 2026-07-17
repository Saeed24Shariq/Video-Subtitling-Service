package com.media.whisper.Controller;

import com.media.whisper.dto.AudioFile;
import com.media.whisper.service.SpeechToTextService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestController
@RequestMapping("/api/v1/whisper")
public class WhisperController {
    SpeechToTextService speechToTextService;
    public WhisperController(SpeechToTextService speechToTextService) {
        this.speechToTextService = speechToTextService;
    }
    @PostMapping("/transcribe")
    public ResponseEntity<String> transcribe(
            @RequestBody AudioFile file
    ) throws IOException, InterruptedException {
        System.out.println("Received fileName: " + file.getFileName());
        speechToTextService.execute(file.getFileName());
        return ResponseEntity.ok("Success");
    }
}

