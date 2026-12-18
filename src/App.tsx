import React, { useState } from 'react'
import { Music, Play, Shuffle, Download, Smartphone, Sparkles, Heart, Layers, Sliders, Radio, ArrowRight, ShieldCheck, Github } from 'lucide-react'

export default function App() {
  const [activeTab, setActiveTab] = useState<'home' | 'features' | 'player'>('home')
  const [isPlaying, setIsPlaying] = useState(false)
  const [volume, setVolume] = useState(80)
  const [liked, setLiked] = useState(true)

  return (
    <div className="min-h-screen bg-[#0d0d0f] text-neutral-100 flex flex-col font-sans">
      {/* Header */}
      <header className="sticky top-0 z-50 backdrop-blur-xl bg-[#0d0d0f]/80 border-b border-white/10 px-6 py-4 flex items-center justify-between">
        <div className="flex items-center gap-3">
          <div className="w-10 h-10 rounded-2xl bg-gradient-to-br from-blue-500 to-indigo-600 flex items-center justify-center shadow-lg shadow-blue-500/30">
            <Music className="w-5 h-5 text-white" />
          </div>
          <div>
            <h1 className="text-lg font-bold tracking-tight text-white flex items-center gap-2">
              NimbleTune
              <span className="text-xs px-2 py-0.5 rounded-full bg-blue-500/20 text-blue-400 border border-blue-500/30 font-medium">v2.1.0</span>
            </h1>
            <p className="text-xs text-neutral-400">Apple Music Styled Android Player with Liquid Glass</p>
          </div>
        </div>

        <nav className="hidden md:flex items-center gap-1 bg-white/5 p-1 rounded-full border border-white/10">
          <button 
            onClick={() => setActiveTab('home')}
            className={`px-4 py-1.5 rounded-full text-xs font-semibold transition-all ${activeTab === 'home' ? 'bg-blue-600 text-white shadow-md' : 'text-neutral-400 hover:text-white'}`}
          >
            Overview
          </button>
          <button 
            onClick={() => setActiveTab('features')}
            className={`px-4 py-1.5 rounded-full text-xs font-semibold transition-all ${activeTab === 'features' ? 'bg-blue-600 text-white shadow-md' : 'text-neutral-400 hover:text-white'}`}
          >
            Features & Fresnel UI
          </button>
          <button 
            onClick={() => setActiveTab('player')}
            className={`px-4 py-1.5 rounded-full text-xs font-semibold transition-all ${activeTab === 'player' ? 'bg-blue-600 text-white shadow-md' : 'text-neutral-400 hover:text-white'}`}
          >
            Interactive Player Preview
          </button>
        </nav>

        <a 
          href="https://github.com" 
          target="_blank" 
          rel="noreferrer"
          className="flex items-center gap-2 px-4 py-2 rounded-full bg-white/10 hover:bg-white/15 border border-white/10 text-xs font-semibold transition-all shadow-sm"
        >
          <Github className="w-4 h-4" />
          <span>GitHub</span>
        </a>
      </header>

      {/* Main Content */}
      <main className="flex-1 max-w-6xl w-full mx-auto px-6 py-12">
        {activeTab === 'home' && (
          <div className="space-y-16 animate-fadeIn">
            {/* Hero Section */}
            <div className="grid grid-cols-1 lg:grid-cols-2 gap-12 items-center">
              <div className="space-y-6">
                <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full bg-blue-500/10 border border-blue-500/20 text-blue-400 text-xs font-semibold">
                  <Sparkles className="w-3.5 h-3.5" />
                  <span>Powered by Jetpack Compose & Fresnel Glass Design</span>
                </div>
                <h2 className="text-4xl lg:text-5xl font-extrabold tracking-tight text-white leading-tight">
                  The ultimate <span className="text-transparent bg-clip-text bg-gradient-to-r from-blue-400 to-indigo-400">Apple Music inspired</span> player for Android.
                </h2>
                <p className="text-neutral-300 text-base leading-relaxed">
                  NimbleTune combines fluid Liquid Glass shaders, micro-interactions, seamless crossfade playback, and robust local and YouTube streaming into a breathtaking native music experience.
                </p>
                <div className="flex flex-wrap gap-4 pt-2">
                  <button 
                    onClick={() => setActiveTab('player')}
                    className="px-6 py-3 rounded-2xl bg-blue-600 hover:bg-blue-500 text-white font-semibold text-sm flex items-center gap-2 shadow-lg shadow-blue-600/30 transition-all transform hover:-translate-y-0.5"
                  >
                    <Play className="w-4 h-4 fill-current" />
                    <span>Try Interactive Player</span>
                  </button>
                  <button 
                    onClick={() => setActiveTab('features')}
                    className="px-6 py-3 rounded-2xl bg-white/10 hover:bg-white/15 border border-white/10 font-semibold text-sm flex items-center gap-2 transition-all"
                  >
                    <span>Explore Features</span>
                    <ArrowRight className="w-4 h-4" />
                  </button>
                </div>
              </div>

              {/* Preview Phone Mockup */}
              <div className="relative flex justify-center">
                <div className="absolute inset-0 bg-gradient-to-tr from-blue-600/20 to-indigo-600/20 rounded-3xl blur-2xl -z-10" />
                <div className="w-[300px] h-[600px] rounded-[40px] bg-[#161619] border-4 border-white/15 p-4 shadow-2xl flex flex-col justify-between relative overflow-hidden">
                  {/* Status Bar */}
                  <div className="flex justify-between items-center text-xs text-neutral-400 px-2 pt-1">
                    <span>4:20</span>
                    <div className="w-20 h-4 bg-black rounded-full" />
                    <span>88%</span>
                  </div>

                  {/* Album Art Mockup */}
                  <div className="my-auto space-y-4 text-center">
                    <div className="w-48 h-48 mx-auto rounded-2xl bg-gradient-to-br from-purple-600 to-blue-600 shadow-2xl flex items-center justify-center relative overflow-hidden group">
                      <div className="absolute inset-0 bg-black/20" />
                      <Music className="w-16 h-16 text-white/80" />
                    </div>
                    <div>
                      <h3 className="font-bold text-white text-lg">Thriller</h3>
                      <p className="text-xs text-neutral-400">Michael Jackson</p>
                    </div>
                  </div>

                  {/* Bottom Tab Bar Mockup */}
                  <div className="backdrop-blur-md bg-white/10 border border-white/10 rounded-full p-2 flex justify-around items-center">
                    <div className="flex flex-col items-center text-blue-400">
                      <div className="w-6 h-6 rounded-full bg-blue-500/20 flex items-center justify-center">
                        <Play className="w-3 h-3 fill-current" />
                      </div>
                      <span className="text-[10px] font-medium mt-0.5">Home</span>
                    </div>
                    <div className="flex flex-col items-center text-neutral-400">
                      <Music className="w-5 h-5" />
                      <span className="text-[10px] font-medium mt-0.5">Library</span>
                    </div>
                    <div className="flex flex-col items-center text-neutral-400">
                      <Radio className="w-5 h-5" />
                      <span className="text-[10px] font-medium mt-0.5">Browse</span>
                    </div>
                  </div>
                </div>
              </div>
            </div>

            {/* Feature Highlights Grid */}
            <div className="grid grid-cols-1 md:grid-cols-3 gap-6 pt-8">
              <div className="p-6 rounded-3xl bg-white/5 border border-white/10 space-y-3 backdrop-blur-md">
                <div className="w-12 h-12 rounded-2xl bg-blue-500/10 border border-blue-500/20 flex items-center justify-center text-blue-400">
                  <Layers className="w-6 h-6" />
                </div>
                <h3 className="text-lg font-bold text-white">Liquid Glass & Fresnel UI</h3>
                <p className="text-neutral-400 text-sm leading-relaxed">
                  Immersive specular highlights, responsive glass cards, and continuous curvature pill buttons matching iOS design standards.
                </p>
              </div>
              <div className="p-6 rounded-3xl bg-white/5 border border-white/10 space-y-3 backdrop-blur-md">
                <div className="w-12 h-12 rounded-2xl bg-indigo-500/10 border border-indigo-500/20 flex items-center justify-center text-indigo-400">
                  <Sliders className="w-6 h-6" />
                </div>
                <h3 className="text-lg font-bold text-white">Zero-Gap Crossfade</h3>
                <p className="text-neutral-400 text-sm leading-relaxed">
                  Advanced ExoPlayer multi-instance crossfading with instantaneous gain blend handoffs and zero playback stutter.
                </p>
              </div>
              <div className="p-6 rounded-3xl bg-white/5 border border-white/10 space-y-3 backdrop-blur-md">
                <div className="w-12 h-12 rounded-2xl bg-purple-500/10 border border-purple-500/20 flex items-center justify-center text-purple-400">
                  <Download className="w-6 h-6" />
                </div>
                <h3 className="text-lg font-bold text-white">Offline & Cloud Sync</h3>
                <p className="text-neutral-400 text-sm leading-relaxed">
                  Robust local audio file indexing, high-res thumbnails, favorites sync, and offline downloads with progress states.
                </p>
              </div>
            </div>
          </div>
        )}

        {activeTab === 'features' && (
          <div className="space-y-8 animate-fadeIn max-w-3xl mx-auto">
            <div className="text-center space-y-3">
              <h2 className="text-3xl font-bold text-white">Fresnel & Glass Design Architecture</h2>
              <p className="text-neutral-400 text-sm">Everything built from the ground up for crisp typography and authentic Cupertino ergonomics.</p>
            </div>

            <div className="space-y-4">
              {[
                { title: "Apple Music Player Menu", desc: "Redesigned iOS-style bottom sheet menu with grouped sections, track thumbnail header, quick action tiles, and capsule volume slider." },
                { title: "Anchored Cascading Menus", desc: "Replaced standard Material dropdowns with smooth animated popup cascading menus for trending regions and queue overflow actions." },
                { title: "Responsive Dialogs & Sheets", desc: "Adaptive sizing (300dp–400dp max width) with FlowRow action buttons preventing any text truncation or button crushing." },
                { title: "Dynamic Text Size Scaling", desc: "Full support for Small, Medium, Follow System, Large, and Extra Large app text sizing throughout all screens." },
              ].map((item, i) => (
                <div key={i} className="p-5 rounded-2xl bg-white/5 border border-white/10 flex items-start gap-4">
                  <div className="w-8 h-8 rounded-full bg-blue-500/20 text-blue-400 flex items-center justify-center font-bold text-xs shrink-0 mt-0.5">
                    {i + 1}
                  </div>
                  <div>
                    <h3 className="font-bold text-white text-base">{item.title}</h3>
                    <p className="text-sm text-neutral-400 mt-1">{item.desc}</p>
                  </div>
                </div>
              ))}
            </div>
          </div>
        )}

        {activeTab === 'player' && (
          <div className="max-w-md mx-auto space-y-6 animate-fadeIn">
            <div className="text-center space-y-2">
              <h2 className="text-2xl font-bold text-white">Interactive Player & Controls</h2>
              <p className="text-xs text-neutral-400">Preview the sleek audio controls, capsule slider, and like toggle.</p>
            </div>

            <div className="p-6 rounded-3xl bg-[#161619] border border-white/15 shadow-2xl space-y-6">
              <div className="flex items-center justify-between">
                <span className="text-xs uppercase tracking-wider text-neutral-500 font-semibold">Now Playing</span>
                <button 
                  onClick={() => setLiked(!liked)}
                  className="w-8 h-8 rounded-full bg-white/5 hover:bg-white/10 flex items-center justify-center transition-all"
                >
                  <Heart className={`w-4 h-4 ${liked ? 'text-red-500 fill-current' : 'text-neutral-400'}`} />
                </button>
              </div>

              <div className="space-y-4 text-center">
                <div className="w-56 h-56 mx-auto rounded-2xl bg-gradient-to-tr from-blue-600 to-indigo-700 shadow-xl flex items-center justify-center relative overflow-hidden">
                  <Music className="w-20 h-20 text-white/90 animate-pulse" />
                </div>
                <div>
                  <h3 className="text-lg font-bold text-white">Bad (Remastered)</h3>
                  <p className="text-sm text-neutral-400">Michael Jackson</p>
                </div>
              </div>

              {/* Volume Slider Preview */}
              <div className="space-y-2 bg-white/5 p-4 rounded-2xl border border-white/10">
                <div className="flex justify-between text-xs text-neutral-400">
                  <span>Volume</span>
                  <span>{volume}%</span>
                </div>
                <input 
                  type="range" 
                  min="0" 
                  max="100" 
                  value={volume}
                  onChange={(e) => setVolume(Number(e.target.value))}
                  className="w-full accent-blue-500 cursor-pointer"
                />
              </div>

              {/* Play / Pause Controls */}
              <div className="flex items-center justify-center gap-6 pt-2">
                <button 
                  onClick={() => setIsPlaying(!isPlaying)}
                  className="w-16 h-16 rounded-full bg-white text-neutral-950 flex items-center justify-center shadow-xl hover:scale-105 transition-all"
                >
                  {isPlaying ? (
                    <div className="w-5 h-5 bg-neutral-950 rounded-sm" />
                  ) : (
                    <Play className="w-6 h-6 fill-current ml-1" />
                  )}
                </button>
              </div>
            </div>
          </div>
        )}
      </main>

      {/* Footer */}
      <footer className="border-t border-white/10 py-6 text-center text-xs text-neutral-500">
        <p>© 2026 NimbleTune. Built with Jetpack Compose & Fresnel Glass.</p>
      </footer>
    </div>
  )
}
