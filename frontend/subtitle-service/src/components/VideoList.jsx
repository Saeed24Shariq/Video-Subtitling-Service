import React, { useState } from 'react';
import { Play, Download, Film, X } from 'lucide-react';

export default function VideoList({ videos, onRefresh }) {
  const [playingVideo, setPlayingVideo] = useState(null);

  const handleDownload = (video) => {
    window.open(`http://localhost:8082/api/v1/ffmpeg/videos/${video}`, '_blank');
  };

  return (
    <div className="card glass-card">
      <div className="card-header flex items-center justify-between">
        <div>
          <h2 className="card-title">Processed Videos</h2>
          <p className="card-subtitle">List of videos with embedded subtitles.</p>
        </div>
        <button className="btn-secondary btn-sm" onClick={onRefresh}>
          Refresh
        </button>
      </div>

      {videos.length === 0 ? (
        <div className="empty-state">
          <Film size={48} className="empty-icon text-muted" />
          <p className="empty-text">No processed videos found yet.</p>
          <p className="empty-subtext">Process a video above to see it here.</p>
        </div>
      ) : (
        <div className="video-grid">
          {videos.map((video, idx) => (
            <div key={idx} className="video-item">
              <div className="video-thumb">
                <Film size={24} className="text-secondary" />
              </div>
              <div className="video-details">
                <span className="video-name" title={video}>{video}</span>
              </div>
              <div className="video-actions">
                <button
                  className="btn-icon"
                  title="Play video"
                  onClick={() => setPlayingVideo(video)}
                >
                  <Play size={18} />
                </button>
                <button
                  className="btn-icon"
                  title="Download video"
                  onClick={() => handleDownload(video)}
                >
                  <Download size={18} />
                </button>
              </div>
            </div>
          ))}
        </div>
      )}

      {playingVideo && (
        <div className="modal-overlay" onClick={() => setPlayingVideo(null)}>
          <div className="modal-content glass-card" onClick={(e) => e.stopPropagation()}>
            <div className="modal-header">
              <span className="modal-title truncate">{playingVideo}</span>
              <button className="btn-close" onClick={() => setPlayingVideo(null)}>
                <X size={20} />
              </button>
            </div>
            <div className="modal-body">
              <video
                src={`http://localhost:8082/api/v1/ffmpeg/videos/${playingVideo}`}
                controls
                autoPlay
                className="modal-video-player"
              />
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
