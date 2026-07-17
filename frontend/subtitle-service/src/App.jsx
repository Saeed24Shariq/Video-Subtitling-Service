import { useState, useEffect } from 'react'
import { Client } from '@stomp/stompjs'
import SockJS from 'sockjs-client'
import VideoUploader from './components/VideoUploader'
import ProgressIndicator from './components/ProgressIndicator'
import VideoList from './components/VideoList'
import { Tv, Wifi, WifiOff } from 'lucide-react'
import './App.css'

function App() {
  const [videos, setVideos] = useState([]);
  const [isProcessing, setIsProcessing] = useState(() => {
    const saved = localStorage.getItem('subcast_processing');
    if (saved) {
      try {
        const parsed = JSON.parse(saved);
        return parsed.isProcessing || false;
      } catch (e) {
        return false;
      }
    }
    return false;
  });
  const [currentStep, setCurrentStep] = useState(() => {
    const saved = localStorage.getItem('subcast_processing');
    if (saved) {
      try {
        const parsed = JSON.parse(saved);
        return parsed.currentStep || '';
      } catch (e) {
        return '';
      }
    }
    return '';
  });
  const [progress, setProgress] = useState(() => {
    const saved = localStorage.getItem('subcast_processing');
    if (saved) {
      try {
        const parsed = JSON.parse(saved);
        return parsed.progress || 0;
      } catch (e) {
        return 0;
      }
    }
    return 0;
  });
  const [processingFileName, setProcessingFileName] = useState(() => {
    const saved = localStorage.getItem('subcast_processing');
    if (saved) {
      try {
        const parsed = JSON.parse(saved);
        return parsed.fileName || '';
      } catch (e) {
        return '';
      }
    }
    return '';
  });
  const [error, setError] = useState(null);
  const [wsConnected, setWsConnected] = useState(false);

  const fetchVideos = async () => {
    try {
      const response = await fetch('http://localhost:8082/api/v1/ffmpeg/videos');
      if (response.ok) {
        const data = await response.json();
        setVideos(data);
      }
    } catch (e) {
      console.error('Failed to fetch videos:', e);
    }
  };

  const handleUploadComplete = async (filePath) => {
    setError(null);
    const baseName = filePath.split(/[/\\]/).pop();
    
    setCurrentStep('Extracting the Audio.....');
    setProgress(0);
    setIsProcessing(true);
    setProcessingFileName(baseName);

    localStorage.setItem('subcast_processing', JSON.stringify({
      fileName: baseName,
      isProcessing: true,
      progress: 0,
      currentStep: 'Extracting the Audio.....'
    }));

    try {
      const response = await fetch('http://localhost:8082/api/v1/ffmpeg/addSubtitle', {
        method: 'POST',
        headers: {
          'Content-Type': 'application/json',
        },
        body: JSON.stringify({ fileName: filePath }),
      });

      if (!response.ok) {
        throw new Error('Failed to initiate subtitle generation');
      }
    } catch (err) {
      setError(err.message || 'Error processing video.');
      setIsProcessing(false);
      localStorage.removeItem('subcast_processing');
    }
  };

  useEffect(() => {
    const stompClient = new Client({
      webSocketFactory: () => new SockJS('http://localhost:8082/websocket'),
      reconnectDelay: 5000,
      heartbeatIncoming: 4000,
      heartbeatOutgoing: 4000,
      onConnect: () => {
        setWsConnected(true);
        stompClient.subscribe('/topic/ffmpeg', (message) => {
          try {
            const data = JSON.parse(message.body);
            setProgress(data.progress);
            setCurrentStep(data.status);
            
            if (data.progress === 100) {
              setIsProcessing(false);
              localStorage.removeItem('subcast_processing');
              setTimeout(() => {
                fetchVideos();
              }, 1000);
            } else {
              let fName = '';
              try {
                const saved = localStorage.getItem('subcast_processing');
                if (saved) {
                  fName = JSON.parse(saved).fileName || '';
                }
              } catch (err) {}
              
              localStorage.setItem('subcast_processing', JSON.stringify({
                fileName: fName,
                isProcessing: true,
                progress: data.progress,
                currentStep: data.status
              }));
            }
          } catch (e) {
            console.error('Error parsing progress message:', e);
          }
        });
      },
      onDisconnect: () => {
        setWsConnected(false);
      },
      onStompError: (frame) => {
        console.error('Stomp error:', frame);
      }
    });

    stompClient.activate();
    fetchVideos();

    return () => {
      stompClient.deactivate();
    };
  }, []);

  return (
    <div className="app-container">
      <header className="app-header">
        <div className="header-logo">
          <Tv className="logo-icon text-primary" size={32} />
          <h1>SubCast</h1>
          <span className="badge">AI Subtitles</span>
        </div>
        <div className="header-status">
          {wsConnected ? (
            <span className="status-indicator online">
              <Wifi size={14} /> Connection Online
            </span>
          ) : (
            <span className="status-indicator offline">
              <WifiOff size={14} /> Reconnecting...
            </span>
          )}
        </div>
      </header>

      <main className="app-main">
        <div className="grid-layout">
          <div className="main-column">
            {isProcessing ? (
              <ProgressIndicator
                currentStep={currentStep}
                progress={progress}
                fileName={processingFileName}
              />
            ) : (
              <VideoUploader
                onUploadComplete={handleUploadComplete}
                isProcessing={isProcessing}
              />
            )}
            
            {error && (
              <div className="error-banner animate-slide-up">
                <p>{error}</p>
                <button className="btn-secondary btn-sm" onClick={() => setError(null)}>Dismiss</button>
              </div>
            )}
          </div>

          <div className="side-column">
            <VideoList
              videos={videos}
              onRefresh={fetchVideos}
            />
          </div>
        </div>
      </main>

      <footer className="app-footer">
        <p>&copy; {new Date().getFullYear()} SubCast. Automated Subtitle Generation Service.</p>
      </footer>
    </div>
  );
}

export default App
