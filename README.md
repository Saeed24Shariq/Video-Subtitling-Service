# SubCast: AI-Powered Subtitle Service

SubCast is a self-hosted, distributed application that automates the generation and embedding of subtitles into video files. By combining a modern React frontend with a Spring Boot microservice backend, the system extracts audio from videos, runs speech-to-text transcription via Whisper, and overlays subtitle files (.srt) back into the video using FFmpeg.

---

## Table of Contents
1. [System Architecture](#system-architecture)
2. [Project Directory Structure](#project-directory-structure)
3. [Component Walkthrough](#component-walkthrough)
   - [React Frontend (SubCast)](#1-react-frontend-subcast)
   - [FFmpeg Coordinator Service](#2-ffmpeg-coordinator-service)
   - [Whisper Transcription Service](#3-whisper-transcription-service)
   - [Protocol Buffers (Proto) Module](#4-protocol-buffers-proto-module)
4. [Prerequisites](#prerequisites)
5. [Setup & Running Instructions](#setup--running-instructions)
   - [Step 1: Start the Whisper Service](#step-1-start-the-whisper-service)
   - [Step 2: Start the FFmpeg Service](#step-2-start-the-ffmpeg-service)
   - [Step 3: Start the React Frontend](#step-3-start-the-react-frontend)
6. [API & Event Schema](#api--event-schema)

---

## System Architecture

The project is structured as three primary cooperating layers communicating over REST, gRPC, and WebSockets (STOMP):

```mermaid
graph TD
    Client[React Frontend / SubCast] -- 1. Upload Video (REST) --> FFmpeg[FFmpeg Service :8082]
    Client -- 2. Trigger Processing (REST) --> FFmpeg
    FFmpeg -- 3. Extract Audio (FFmpeg CLI) --> Audio[(WAV File)]
    FFmpeg -- 4. Transcribe File (gRPC :9091) --> Whisper[Whisper Service :8081]
    Whisper -- 5. Execute Whisper CLI --> SRT[(SRT Subtitle File)]
    Whisper -- 6. Return SRT Path (gRPC) --> FFmpeg
    FFmpeg -- 7. Hard-embed Subtitles (FFmpeg CLI) --> Video[(Subtitled MP4)]
    FFmpeg -- 8. Stream Progress (WebSocket / STOMP) --> Client
```

1. **User Interaction**: The user uploads a video via the frontend to the FFmpeg Service.
2. **Audio Extraction**: The FFmpeg Service invokes local FFmpeg to extract audio as a 16kHz mono WAV file.
3. **Speech-to-Text Transcription**: The FFmpeg Service sends the WAV path via gRPC to the Whisper Service, which executes `whisper-cli` to produce an SRT subtitle file.
4. **Embedding**: The FFmpeg Service takes the SRT path and embeds it directly into the video stream as a subtitle track.
5. **Real-time Updates**: Throughout the process, the FFmpeg Service streams progress details (e.g., 30% - Extracting Audio, 50% - Transcribing) to the frontend via WebSockets.

---

## Project Directory Structure

```text
subtite_service/
├── README.md                  # This file
├── backend/                   # Spring Boot Multi-Module Gradle Project
│   ├── settings.gradle        # Project modular structure configuration
│   ├── build.gradle           # Root gradle configuration
│   ├── proto/                 # gRPC contract and generated Java stubs
│   ├── ffmpeg/                # REST Controller & FFmpeg workflow coordinator
│   └── whisper-service/       # gRPC server wrapping Whisper.cpp execution
├── frontend/                  # React + Vite client application
│   └── subtitle-service/
└── output/                    # Shared workspace storage directory
    ├── input/                 # Raw uploaded videos
    ├── audio/                 # Extracted mono audio tracks
    ├── text/                  # Transcribed SRT subtitle files
    └── video/                 # Final subtitled videos
```

---

## Component Walkthrough

### 1. React Frontend (SubCast)
* **Path**: `frontend/subtitle-service`
* **Technologies**: React 19, Vite, Tailwind CSS, Lucide icons, SockJS, and StompJS.
* **Key Components**:
  - `App.jsx`: Manages WS connection states, initiates transcription requests, polls/fetches lists of completed videos, and handles WebSocket messages.
  - `VideoUploader.jsx`: Drag-and-drop or select interface uploading raw files to the FFmpeg REST controller.
  - `ProgressIndicator.jsx`: Visual status bar mapped to processing stages.
  - `VideoList.jsx`: Displays completed subtitled videos available for download or inline viewing with native browser players.
* **Resilience**: Stores active job metadata (file name, current progress state, step) in the browser's `localStorage` under `subcast_processing`. If the browser is refreshed mid-job, the state is recovered and WebSocket connection re-subscribes to continue reporting progress seamlessly.

### 2. FFmpeg Coordinator Service
* **Path**: `backend/ffmpeg`
* **Port**: HTTP `8082`, WebSockets `/websocket`
* **Key Classes**:
  - `com.media.ffmpeg.controller.FFmpegController`: Exposes HTTP endpoints for uploads, list/stream files, and trigger subtitle overlays.
  - `com.media.ffmpeg.service.FFmpegService`: Coordinates the async flow. Uses `CompletableFuture.runAsync` and resilience hooks to process videos.
  - `com.media.ffmpeg.config.FFmpegConfig`: Handles command execution builders. Starts processes for:
    - Audio Extraction: `ffmpeg -i <input> -vn -ac 1 -ar 16000 <output.wav>`
    - Subtitle Burning: `ffmpeg -i <input> -vf subtitles=<srt_file> -c:a copy <output.mp4>`
* **Resilience**: Features `@Bulkhead(name = "embedSubtitle")` configuration powered by `resilience4j` to prevent concurrent video processing tasks from overloading CPU/memory limits. Fallbacks gracefully if the thread pool queue overflows.

### 3. Whisper Transcription Service
* **Path**: `backend/whisper-service`
* **Port**: HTTP `8081`, gRPC `9091`
* **Key Classes**:
  - `com.media.whisper.grpc.WhisperGrpcServerService`: Implements the `MediaService/TranscribeFile` server method defined in Protobuf.
  - `com.media.whisper.service.SpeechToTextService`: Validates outputs and creates directory paths.
  - `com.media.whisper.config.WhisperConfig`: Wraps local OS processes running Whisper.cpp:
    - Transcribe Command: `<whisper-cli> -m <model> -f <audio> -l en -nt -osrt -of <output_prefix>`
* **Configuration**: Leverages external binary path variables for `/whisper-cli` and custom localized language models (e.g., `ggml-tiny.en.bin`).

### 4. Protocol Buffers (Proto) Module
* **Path**: `backend/proto`
* **Specification**: `src/main/proto/media.proto`
* Defines gRPC messaging types:
  - `Status`: Enumerable states (`PENDING`, `COMPLETED`, `FAILED`).
  - `TranscribeRequest`: Carries absolute `filePath` input path.
  - `TranscribeResponse`: Returns `transcodedTextFilePath` (SRT path), `status`, and status messaging.
  - `MediaService`: Exposes the unary method `TranscribeFile`.

---

## Prerequisites

Before starting the applications, ensure your target machine has:
1. **Java Development Kit (JDK 21)** or higher.
2. **Node.js** (v18+) & **npm**.
3. **FFmpeg** installed and accessible in the system path (`ffmpeg -version` should execute).
4. **Whisper.cpp** compiled executable and an English model downloaded:
   - [Whisper.cpp Repository](https://github.com/ggerganov/whisper.cpp)
   - Ensure the path to the built `whisper-cli` executable and the `.bin` model matches your properties in [whisper-service application.yml](file:///home/ghaznix/IdeaProjects/subtite_service/backend/whisper-service/src/main/resources/application.yml).

---

## Setup & Running Instructions

Open terminal windows for each step:

### Step 1: Start the Whisper Service
1. Navigate to the backend directory:
   ```bash
   cd backend
   ```
2. Build and run the `whisper-service` module:
   ```bash
   ./gradlew :whisper-service:bootRun
   ```
   *The gRPC server will start and listen on port `9091`.*

### Step 2: Start the FFmpeg Service
1. Navigate to the backend directory:
   ```bash
   cd backend
   ```
2. Build and run the `ffmpeg` module:
   ```bash
   ./gradlew :ffmpeg:bootRun
   ```
   *The web server will start and listen on port `8082`.*

### Step 3: Start the React Frontend
1. Navigate to the frontend app directory:
   ```bash
   cd frontend/subtitle-service
   ```
2. Install dependencies:
   ```bash
   npm install
   ```
3. Launch the development server:
   ```bash
   npm run dev
   ```
   *Open your browser to the URL displayed in the terminal (typically `http://localhost:5173`).*

---

## API & Event Schema

### REST Endpoints (FFmpeg Service - Port 8082)
* **`POST /api/v1/ffmpeg/upload`**: Accepts standard file uploads (`multipart/form-data`) under parameters name `file`. Returns absolute location of saved video.
* **`POST /api/v1/ffmpeg/addSubtitle`**: Takes a JSON body specifying `fileName`. Triggers asynchronous transcription extraction.
  ```json
  { "fileName": "/absolute/path/to/uploaded/video.mp4" }
  ```
* **`GET /api/v1/ffmpeg/videos`**: Returns list of files currently inside the output subtitled videos directory.
* **`GET /api/v1/ffmpeg/videos/{fileName}`**: Downloads or inline-streams a processed video.

### WebSocket Topics
* **`/topic/ffmpeg`**: Broadcasts active processing updates. Payload details:
  ```json
  {
    "status": "Transcribing the Audio...",
    "progress": 50,
    "filePath": null
  }
  ```
# Video-Subtitling-Service
# Video-Subtitling-Service
# Video-Subtitling-Service
