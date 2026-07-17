package com.media.ffmpeg.dto;

import com.media.ffmpeg.util.Status;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@AllArgsConstructor
@NoArgsConstructor
@Getter
@Setter
public class MediaResponseDto {
    private String fileName;
    private String message;
    private Status status;
}
