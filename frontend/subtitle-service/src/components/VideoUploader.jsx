import React, { useState, useRef } from 'react';
import { Upload, FileVideo, AlertCircle } from 'lucide-react';

export default function VideoUploader({ onUploadComplete, isProcessing }) {
  const [dragActive, setDragActive] = useState(false);
  const [file, setFile] = useState(null);
  const [uploadProgress, setUploadProgress] = useState(0);
  const [isUploading, setIsUploading] = useState(false);
  const [error, setError] = useState(null);
  const inputRef = useRef(null);

  const handleDrag = (e) => {
    e.preventDefault();
    e.stopPropagation();
    if (e.type === "dragenter" || e.type === "dragover") {
      setDragActive(true);
    } else if (e.type === "dragleave") {
      setDragActive(false);
    }
  };

  const handleDrop = (e) => {
    e.preventDefault();
    e.stopPropagation();
    setDragActive(false);
    
    if (e.dataTransfer.files && e.dataTransfer.files[0]) {
      const droppedFile = e.dataTransfer.files[0];
      if (droppedFile.type.startsWith('video/')) {
        setFile(droppedFile);
        setError(null);
      } else {
        setError('Please drop a valid video file.');
      }
    }
  };

  const handleChange = (e) => {
    e.preventDefault();
    if (e.target.files && e.target.files[0]) {
      const selectedFile = e.target.files[0];
      if (selectedFile.type.startsWith('video/')) {
        setFile(selectedFile);
        setError(null);
      } else {
        setError('Please select a valid video file.');
      }
    }
  };

  const triggerInput = () => {
    inputRef.current.click();
  };

  const handleUpload = async () => {
    if (!file) return;

    setIsUploading(true);
    setError(null);
    setUploadProgress(0);

    const formData = new FormData();
    formData.append('file', file);

    try {
      const xhr = new XMLHttpRequest();
      xhr.open('POST', 'http://localhost:8082/api/v1/ffmpeg/upload', true);

      xhr.upload.onprogress = (e) => {
        if (e.lengthComputable) {
          const percentComplete = Math.round((e.loaded / e.total) * 100);
          setUploadProgress(percentComplete);
        }
      };

      xhr.onload = () => {
        if (xhr.status >= 200 && xhr.status < 300) {
          try {
            const response = JSON.parse(xhr.responseText);
            setIsUploading(false);
            setFile(null);
            setUploadProgress(0);
            onUploadComplete(response.fileName);
          } catch (err) {
            setError('Failed to parse upload response.');
            setIsUploading(false);
          }
        } else {
          setError(`Upload failed with status: ${xhr.status}`);
          setIsUploading(false);
        }
      };

      xhr.onerror = () => {
        setError('Network error occurred during upload.');
        setIsUploading(false);
      };

      xhr.send(formData);
    } catch (err) {
      setError('An error occurred during upload initiation.');
      setIsUploading(false);
    }
  };

  return (
    <div className="card glass-card">
      <div className="card-header">
        <h2 className="card-title">Upload Video</h2>
        <p className="card-subtitle">Upload a video file to auto-transcribe and burn subtitles into it.</p>
      </div>

      <div
        className={`drag-zone ${dragActive ? 'active' : ''} ${file ? 'has-file' : ''}`}
        onDragEnter={handleDrag}
        onDragOver={handleDrag}
        onDragLeave={handleDrag}
        onDrop={handleDrop}
        onClick={!isUploading && !isProcessing && !file ? triggerInput : null}
      >
        <input
          ref={inputRef}
          type="file"
          className="file-input"
          accept="video/*"
          onChange={handleChange}
          disabled={isUploading || isProcessing}
        />

        {file ? (
          <div className="file-details">
            <FileVideo className="file-icon" size={48} />
            <div className="file-info">
              <span className="file-name">{file.name}</span>
              <span className="file-size">{(file.size / (1024 * 1024)).toFixed(2)} MB</span>
            </div>
            {!isUploading && !isProcessing && (
              <button className="btn-secondary btn-sm" onClick={(e) => { e.stopPropagation(); setFile(null); }}>
                Remove
              </button>
            )}
          </div>
        ) : (
          <div className="drag-content">
            <div className="upload-icon-wrapper">
              <Upload className="upload-icon" size={24} />
            </div>
            <p className="drag-text">Drag & drop your video here, or <span className="highlight-text">browse files</span></p>
            <p className="drag-hint">Supports MP4, WebM, MOV, and other video types.</p>
          </div>
        )}
      </div>

      {error && (
        <div className="error-alert">
          <AlertCircle size={18} />
          <span>{error}</span>
        </div>
      )}

      {isUploading && (
        <div className="progress-section">
          <div className="progress-details">
            <span>Uploading file...</span>
            <span>{uploadProgress}%</span>
          </div>
          <div className="progress-bar-container">
            <div className="progress-bar-fill animate-pulse" style={{ width: `${uploadProgress}%` }} />
          </div>
        </div>
      )}

      {file && !isUploading && !isProcessing && (
        <button className="btn-primary w-full mt-4" onClick={handleUpload}>
          Process Video
        </button>
      )}
    </div>
  );
}
