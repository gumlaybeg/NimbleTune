# NimbleTune v0.9.0

## What's Changed

### 🎛️ Studio Player & Scrubber Enhancements
* **Scrubber & Progress Fixes**: Fixed progress bar slider snap-back, freezing during drags, and stale duration calculations (`1:32 / -2:45` and `-0:00`).
* **Optimistic Seeking**: Instant slider and position updates without waiting for network buffer roundtrips.
* **Streamlined UI**: Removed redundant and overlapping action buttons in expanded player mode.

### 🎤 Synchronized Lyrics Overhaul
* **Auto-Scroll Jitter Fix**: Configured touch-slop thresholds so taps and subtle interactions no longer inadvertently disable auto-scroll or trigger unnecessary sync alerts.
* **Instant Seek on Tap**: Tapping a lyric line immediately transitions playback position and target line highlight smoothly.
* **Readable Inactive Lines**: Enhanced typography opacity curves on dynamic light and dark backgrounds for high legibility.
* **Expanded Viewport**: Trimmed oversized fade masks to keep more active and upcoming lyric lines visible.

### 💎 YouTube Premium Songs Visibility & Fallback Playback
* **Full Premium Visibility**: YouTube Premium-only tracks are now fully visible across album tracklists, artist pages, search summaries, and user libraries instead of being silently omitted.
* **Premium Pill Badge**: Clear Material 3 badge indicators identifying subscriber-exclusive tracks.
* **Automatic Audio Fallback**: Intelligent fallback resolver searches alternative playable audio and video releases automatically so playback never halts.

### 💾 Audio Export Fix
* **WebM / Opus Remuxing**: Resolved `IllegalArgumentException: Unsupported MIME type audio/webm` during audio exports by standardizing container formats and metadata tagging.

---

## Downloads
* **Universal Release APK**: `NimbleTune-0.9.0-universal-release.apk`
* **Version Code**: `8`
* **Version Name**: `0.9.0`

