import React from 'react';
import { Loader2, Music, Type, Video, CheckCircle2 } from 'lucide-react';

export default function ProgressIndicator({ currentStep, progress, fileName }) {
  const steps = [
    { id: 1, label: 'Audio Extraction', target: 30, icon: Music },
    { id: 2, label: 'Speech-to-Text (Whisper)', target: 50, icon: Type },
    { id: 3, label: 'Subtitles Burning (FFmpeg)', target: 70, icon: Video },
    { id: 4, label: 'Finalization & Completion', target: 100, icon: CheckCircle2 }
  ];

  const getStepStatus = (stepTarget) => {
    if (progress >= stepTarget) return 'completed';
    const prevTarget = stepTarget === 30 ? 0 : stepTarget === 50 ? 30 : stepTarget === 70 ? 50 : 70;
    if (progress > prevTarget && progress < stepTarget) return 'active';
    return 'pending';
  };

  return (
    <div className="card glass-card">
      <div className="card-header">
        <h2 className="card-title flex items-center justify-between">
          <span>Processing Video</span>
          <span className="text-primary animate-pulse">{progress}%</span>
        </h2>
        <p className="card-subtitle truncate">File: {fileName}</p>
      </div>

      <div className="progress-track-wrapper">
        <div className="progress-track-bar">
          <div className="progress-track-fill" style={{ width: `${progress}%` }} />
        </div>

        <div className="steps-list">
          {steps.map((step) => {
            const status = getStepStatus(step.target);
            const Icon = step.icon;
            
            return (
              <div key={step.id} className={`step-item ${status}`}>
                <div className="step-icon-wrapper">
                  {status === 'active' ? (
                    <Loader2 className="animate-spin text-primary" size={20} />
                  ) : (
                    <Icon size={20} />
                  )}
                </div>
                <div className="step-content">
                  <span className="step-label">{step.label}</span>
                  {status === 'active' && <span className="step-current-desc">{currentStep}</span>}
                </div>
              </div>
            );
          })}
        </div>
      </div>
    </div>
  );
}
