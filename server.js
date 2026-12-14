const http = require('http');
const fs = require('fs');
const path = require('path');

const rawPort =
  process.env.DEV_PORT ||
  process.env.DEFAULT_APP_PORT ||
  (process.env.PORT && process.env.PORT !== '8080' ? process.env.PORT : '3000');
const PORT = parseInt(rawPort, 10) || 3000;
const APK_PATHS = [
  path.join(__dirname, 'app', 'build', 'outputs', 'apk', 'debug', 'app-debug.apk'),
  path.join(__dirname, '.build-outputs', 'app-debug.apk')
];

function getApkPath() {
  for (const p of APK_PATHS) {
    if (fs.existsSync(p)) return p;
  }
  return null;
}

function getApkInfo() {
  const apkPath = getApkPath();
  if (!apkPath) return { exists: false, size: 0, date: null };
  const stat = fs.statSync(apkPath);
  return {
    exists: true,
    size: (stat.size / (1024 * 1024)).toFixed(1),
    date: stat.mtime.toLocaleString()
  };
}

const server = http.createServer((req, res) => {
  const url = new URL(req.url, `http://${req.headers.host || 'localhost'}`);
  const pathname = url.pathname;

  if (pathname === '/health' || pathname === '/api/health') {
    res.writeHead(200, { 'Content-Type': 'application/json' });
    res.end(JSON.stringify({ status: 'ok', app: 'NimbleTune' }));
    return;
  }

  if (pathname === '/api/status') {
    const info = getApkInfo();
    res.writeHead(200, { 'Content-Type': 'application/json' });
    res.end(JSON.stringify({ status: 'running', apk: info }));
    return;
  }

  if (pathname === '/app-debug.apk' || pathname === '/download') {
    const apkPath = getApkPath();
    if (!apkPath) {
      res.writeHead(404, { 'Content-Type': 'text/plain' });
      res.end('APK not found. Please build the project first.');
      return;
    }
    const stat = fs.statSync(apkPath);
    res.writeHead(200, {
      'Content-Type': 'application/vnd.android.package-archive',
      'Content-Disposition': 'attachment; filename="NimbleTune-debug.apk"',
      'Content-Length': stat.size
    });
    fs.createReadStream(apkPath).pipe(res);
    return;
  }

  // Dashboard HTML
  const apkInfo = getApkInfo();
  const html = `<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>NimbleTune - Android Music Client</title>
  <link rel="preconnect" href="https://fonts.googleapis.com">
  <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
  <link href="https://fonts.googleapis.com/css2?family=Plus+Jakarta+Sans:wght@400;500;600;700;800&family=JetBrains+Mono:wght@400;500&display=swap" rel="stylesheet">
  <style>
    * { box-sizing: border-box; margin: 0; padding: 0; }
    body {
      font-family: 'Plus Jakarta Sans', system-ui, -apple-system, sans-serif;
      background: radial-gradient(circle at 50% 0%, #1e1b4b 0%, #09090b 70%, #030712 100%);
      color: #f8fafc;
      min-height: 100vh;
      display: flex;
      flex-direction: column;
      align-items: center;
      padding: 32px 16px 64px;
      overflow-x: hidden;
    }
    .container {
      width: 100%;
      max-width: 840px;
      margin: 0 auto;
    }
    .glass-card {
      background: rgba(255, 255, 255, 0.04);
      backdrop-filter: blur(24px);
      -webkit-backdrop-filter: blur(24px);
      border: 1px solid rgba(255, 255, 255, 0.1);
      border-radius: 28px;
      padding: 40px;
      box-shadow: 0 20px 50px rgba(0, 0, 0, 0.5), inset 0 1px 0 rgba(255, 255, 255, 0.15);
      position: relative;
      overflow: hidden;
    }
    .glass-card::before {
      content: '';
      position: absolute;
      top: -100px;
      right: -100px;
      width: 260px;
      height: 260px;
      background: radial-gradient(circle, rgba(99, 102, 241, 0.25) 0%, transparent 70%);
      border-radius: 50%;
      pointer-events: none;
    }
    .header {
      display: flex;
      align-items: center;
      gap: 20px;
      margin-bottom: 28px;
    }
    .app-icon {
      width: 72px;
      height: 72px;
      border-radius: 20px;
      background: linear-gradient(135deg, #6366f1 0%, #a855f7 50%, #ec4899 100%);
      display: flex;
      align-items: center;
      justify-content: center;
      box-shadow: 0 10px 25px rgba(99, 102, 241, 0.4);
      flex-shrink: 0;
    }
    .app-icon svg {
      width: 38px;
      height: 38px;
      fill: #ffffff;
    }
    .title-group h1 {
      font-size: 2rem;
      font-weight: 800;
      letter-spacing: -0.03em;
      background: linear-gradient(180deg, #ffffff 0%, #cbd5e1 100%);
      -webkit-background-clip: text;
      -webkit-text-fill-color: transparent;
    }
    .badge {
      display: inline-flex;
      align-items: center;
      gap: 6px;
      background: rgba(34, 197, 94, 0.15);
      color: #4ade80;
      border: 1px solid rgba(34, 197, 94, 0.3);
      padding: 4px 12px;
      border-radius: 9999px;
      font-size: 0.75rem;
      font-weight: 600;
      margin-top: 6px;
    }
    .badge-dot {
      width: 6px;
      height: 6px;
      background: #4ade80;
      border-radius: 50%;
      animation: pulse 2s infinite;
    }
    @keyframes pulse {
      0%, 100% { opacity: 1; transform: scale(1); }
      50% { opacity: 0.5; transform: scale(0.85); }
    }
    .description {
      font-size: 1.05rem;
      line-height: 1.6;
      color: #94a3b8;
      margin-bottom: 32px;
    }
    .download-panel {
      background: linear-gradient(180deg, rgba(99, 102, 241, 0.08) 0%, rgba(168, 85, 247, 0.04) 100%);
      border: 1px solid rgba(99, 102, 241, 0.25);
      border-radius: 20px;
      padding: 24px;
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      justify-content: space-between;
      gap: 20px;
      margin-bottom: 32px;
    }
    .download-meta {
      display: flex;
      flex-direction: column;
      gap: 4px;
    }
    .download-meta .file-name {
      font-family: 'JetBrains Mono', monospace;
      font-weight: 600;
      font-size: 0.95rem;
      color: #f1f5f9;
    }
    .download-meta .file-sub {
      font-size: 0.8rem;
      color: #64748b;
    }
    .btn-download {
      display: inline-flex;
      align-items: center;
      gap: 10px;
      background: linear-gradient(135deg, #6366f1 0%, #8b5cf6 100%);
      color: #ffffff;
      padding: 14px 28px;
      border-radius: 14px;
      text-decoration: none;
      font-weight: 700;
      font-size: 0.95rem;
      box-shadow: 0 8px 20px rgba(99, 102, 241, 0.35);
      transition: all 0.2s cubic-bezier(0.4, 0, 0.2, 1);
    }
    .btn-download:hover {
      transform: translateY(-2px);
      box-shadow: 0 12px 28px rgba(99, 102, 241, 0.5);
      background: linear-gradient(135deg, #4f46e5 0%, #7c3aed 100%);
    }
    .btn-download svg {
      width: 20px;
      height: 20px;
      fill: currentColor;
    }
    .grid {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
      gap: 16px;
      margin-bottom: 32px;
    }
    .feature-card {
      background: rgba(255, 255, 255, 0.02);
      border: 1px solid rgba(255, 255, 255, 0.06);
      border-radius: 18px;
      padding: 20px;
      transition: all 0.2s;
    }
    .feature-card:hover {
      border-color: rgba(99, 102, 241, 0.4);
      background: rgba(99, 102, 241, 0.04);
      transform: translateY(-2px);
    }
    .feature-card h3 {
      font-size: 0.95rem;
      font-weight: 700;
      margin-bottom: 8px;
      color: #f1f5f9;
      display: flex;
      align-items: center;
      gap: 8px;
    }
    .feature-card p {
      font-size: 0.85rem;
      line-height: 1.5;
      color: #64748b;
    }
    .feature-icon {
      font-size: 1.1rem;
    }
    .footer {
      text-align: center;
      font-size: 0.8rem;
      color: #475569;
      margin-top: 12px;
    }
  </style>
</head>
<body>
  <div class="container">
    <div class="glass-card">
      <div class="header">
        <div class="app-icon">
          <svg viewBox="0 0 24 24">
            <path d="M12 3v10.55c-.59-.34-1.27-.55-2-.55-2.21 0-4 1.79-4 4s1.79 4 4 4 4-1.79 4-4V7h4V3h-6z"/>
          </svg>
        </div>
        <div class="title-group">
          <h1>NimbleTune</h1>
          <div class="badge">
            <span class="badge-dot"></span>
            Android Native &bull; Build Ready
          </div>
        </div>
      </div>

      <p class="description">
        NimbleTune is an expressive, privacy-focused native Android YouTube Music client powered by Jetpack Compose, ExoPlayer/Media3, and dynamic Material 3 design with Liquid Glass aesthetic.
      </p>

      <div class="download-panel">
        <div class="download-meta">
          <div class="file-name">app-debug.apk</div>
          <div class="file-sub">Size: ${apkInfo.size} MB &bull; Built with Gradle 9.3.1 &bull; ${apkInfo.date || 'Ready'}</div>
        </div>
        <a class="btn-download" href="/download">
          <svg viewBox="0 0 24 24">
            <path d="M19.35 10.04C18.67 6.59 15.64 4 12 4 9.11 4 6.6 5.64 5.35 8.04 2.34 8.36 0 10.91 0 14c0 3.31 2.69 6 6 6h13c2.76 0 5-2.24 5-5 0-2.64-2.05-4.78-4.65-4.96zM17 13l-5 5-5-5h3V9h4v4h3z"/>
          </svg>
          Download APK
        </a>
      </div>

      <div class="grid">
        <div class="feature-card">
          <h3><span class="feature-icon">✨</span> Liquid Glass UI</h3>
          <p>Multi-layered dynamic glass backdrops with interactive lift and squash physics across all screens.</p>
        </div>
        <div class="feature-card">
          <h3><span class="feature-icon">🎨</span> Studio Player Themes</h3>
          <p>Full support for Immersive Artwork, Live Mesh, Glow Animated, and Blur audio-reactive background designs.</p>
        </div>
        <div class="feature-card">
          <h3><span class="feature-icon">📱</span> BitChord Card Layout</h3>
          <p>Streamlined item cards and rows with configurable Classic layout toggle in Appearance Settings.</p>
        </div>
        <div class="feature-card">
          <h3><span class="feature-icon">🎤</span> Hum & Pitch Recognition</h3>
          <p>Offline pitch analysis and melody matching with real-time audio FFT capture.</p>
        </div>
        <div class="feature-card">
          <h3><span class="feature-icon">🎬</span> Synchronized Video</h3>
          <p>ExoPlayer video texture rendering locked in perfect sync with audio streams and auto-recovery.</p>
        </div>
        <div class="feature-card">
          <h3><span class="feature-icon">📜</span> Metro Syllable Lyrics</h3>
          <p>Fluid character-by-character and syllable synchronized lyrics animations.</p>
        </div>
      </div>

      <div class="footer">
        To install on your phone, download the APK above and enable &ldquo;Install from unknown sources&rdquo; in Android settings.
      </div>
    </div>
  </div>
</body>
</html>`;

  res.writeHead(200, {
    'Content-Type': 'text/html; charset=utf-8',
    'Cache-Control': 'no-cache'
  });
  res.end(html);
});

server.listen(PORT, '0.0.0.0', () => {
  console.log(`NimbleTune Dev Server listening on port ${PORT}`);
});
