import { SoundType } from '../types/alarm';

class AlarmAudioEngine {
  private ctx: AudioContext | null = null;
  private masterGain: GainNode | null = null;
  private loopTimer: number | null = null;
  private vibeTimer: number | null = null;
  private customAudioEl: HTMLAudioElement | null = null;
  private customObjectUrl: string | null = null;
  private isPlaying = false;

  private ensureContext(): AudioContext | null {
    if (typeof window === 'undefined') return null;
    const AudioCtx = window.AudioContext || (window as unknown as { webkitAudioContext: typeof AudioContext }).webkitAudioContext;
    if (!AudioCtx) return null;
    if (!this.ctx) {
      this.ctx = new AudioCtx();
    }
    if (this.ctx.state === 'suspended') {
      this.ctx.resume().catch(() => undefined);
    }
    return this.ctx;
  }

  public unlock() {
    this.ensureContext();
  }

  public setCustomFile(file: File | null) {
    if (this.customObjectUrl) {
      URL.revokeObjectURL(this.customObjectUrl);
      this.customObjectUrl = null;
    }
    if (file) {
      this.customObjectUrl = URL.createObjectURL(file);
    }
  }

  public start(options: {
    soundType: SoundType;
    volumePercent: number;
    gradualVolumeSeconds: number;
    vibrate: boolean;
  }) {
    this.stop();
    this.isPlaying = true;
    const targetGain = Math.min(1, Math.max(0.12, options.volumePercent / 100));

    if (options.vibrate && typeof navigator !== 'undefined' && 'vibrate' in navigator) {
      navigator.vibrate([650, 350, 650, 500]);
      this.vibeTimer = window.setInterval(() => {
        if (this.isPlaying) {
          navigator.vibrate([650, 350, 650, 500]);
        }
      }, 2200);
    }

    if (options.soundType === 'CUSTOM_URI' && this.customObjectUrl) {
      const audio = new Audio(this.customObjectUrl);
      audio.loop = true;
      audio.volume = options.gradualVolumeSeconds > 0 ? 0.12 : targetGain;
      audio.play().catch(() => this.startSynthesized('SYNTH_SIREN', targetGain, options.gradualVolumeSeconds));
      this.customAudioEl = audio;

      if (options.gradualVolumeSeconds > 0) {
        const steps = options.gradualVolumeSeconds * 2;
        let currentStep = 0;
        this.loopTimer = window.setInterval(() => {
          if (!this.isPlaying || !this.customAudioEl || currentStep >= steps) return;
          currentStep++;
          const ratio = currentStep / steps;
          this.customAudioEl.volume = 0.12 + (targetGain - 0.12) * ratio;
        }, 500);
      }
      return;
    }

    this.startSynthesized(options.soundType, targetGain, options.gradualVolumeSeconds);
  }

  public preview(soundType: SoundType, volumePercent: number) {
    this.start({
      soundType,
      volumePercent,
      gradualVolumeSeconds: 0,
      vibrate: false,
    });
    window.setTimeout(() => {
      this.stop();
    }, 1500);
  }

  private startSynthesized(soundType: SoundType, targetGain: number, rampSeconds: number) {
    const ctx = this.ensureContext();
    if (!ctx) return;

    const gain = ctx.createGain();
    const now = ctx.currentTime;
    const startVol = rampSeconds > 0 ? Math.min(0.1, targetGain * 0.2) : targetGain * 0.55;
    gain.gain.setValueAtTime(startVol, now);
    if (rampSeconds > 0) {
      gain.gain.linearRampToValueAtTime(targetGain * 0.55, now + rampSeconds);
    }
    gain.connect(ctx.destination);
    this.masterGain = gain;

    const playCycle = () => {
      if (!this.isPlaying || !this.ctx || !this.masterGain) return;
      const t = this.ctx.currentTime;

      if (soundType === 'SYNTH_PULSE') {
        for (let i = 0; i < 2; i++) {
          const osc = this.ctx.createOscillator();
          const env = this.ctx.createGain();
          osc.type = 'square';
          osc.frequency.setValueAtTime(980, t + i * 0.34);
          env.gain.setValueAtTime(0.001, t + i * 0.34);
          env.gain.linearRampToValueAtTime(0.55, t + i * 0.34 + 0.01);
          env.gain.setValueAtTime(0.55, t + i * 0.34 + 0.18);
          env.gain.exponentialRampToValueAtTime(0.001, t + i * 0.34 + 0.22);
          osc.connect(env).connect(this.masterGain);
          osc.start(t + i * 0.34);
          osc.stop(t + i * 0.34 + 0.24);
        }
        return;
      }

      if (soundType === 'SYNTH_CHIME') {
        const notes = [587.33, 783.99, 1046.5];
        notes.forEach((freq, idx) => {
          if (!this.ctx || !this.masterGain) return;
          const osc = this.ctx.createOscillator();
          const env = this.ctx.createGain();
          osc.type = 'triangle';
          osc.frequency.setValueAtTime(freq, t + idx * 0.22);
          env.gain.setValueAtTime(0.001, t + idx * 0.22);
          env.gain.linearRampToValueAtTime(0.75, t + idx * 0.22 + 0.02);
          env.gain.exponentialRampToValueAtTime(0.001, t + idx * 0.22 + 0.48);
          osc.connect(env).connect(this.masterGain);
          osc.start(t + idx * 0.22);
          osc.stop(t + idx * 0.22 + 0.5);
        });
        return;
      }

      if (soundType === 'DEFAULT_ALARM') {
        [880, 1174.66].forEach((freq, idx) => {
          if (!this.ctx || !this.masterGain) return;
          const osc = this.ctx.createOscillator();
          const env = this.ctx.createGain();
          osc.type = 'sine';
          osc.frequency.setValueAtTime(freq, t + idx * 0.24);
          env.gain.setValueAtTime(0.001, t + idx * 0.24);
          env.gain.linearRampToValueAtTime(0.85, t + idx * 0.24 + 0.02);
          env.gain.exponentialRampToValueAtTime(0.001, t + idx * 0.24 + 0.22);
          osc.connect(env).connect(this.masterGain);
          osc.start(t + idx * 0.24);
          osc.stop(t + idx * 0.24 + 0.24);
        });
        return;
      }

      // SYNTH_SIREN: dual-harmonic urgent sweep
      const osc1 = this.ctx.createOscillator();
      const osc2 = this.ctx.createOscillator();
      const env = this.ctx.createGain();
      osc1.type = 'sawtooth';
      osc2.type = 'sine';
      osc1.frequency.setValueAtTime(680, t);
      osc1.frequency.linearRampToValueAtTime(1420, t + 0.62);
      osc2.frequency.setValueAtTime(1360, t);
      osc2.frequency.linearRampToValueAtTime(2100, t + 0.62);
      env.gain.setValueAtTime(0.001, t);
      env.gain.linearRampToValueAtTime(0.45, t + 0.04);
      env.gain.setValueAtTime(0.45, t + 0.58);
      env.gain.exponentialRampToValueAtTime(0.001, t + 0.72);
      osc1.connect(env);
      osc2.connect(env);
      env.connect(this.masterGain);
      osc1.start(t);
      osc2.start(t);
      osc1.stop(t + 0.74);
      osc2.stop(t + 0.74);
    };

    playCycle();
    const intervalMs = soundType === 'SYNTH_CHIME' ? 1150 : 880;
    this.loopTimer = window.setInterval(playCycle, intervalMs);
  }

  public stop() {
    this.isPlaying = false;
    if (this.loopTimer !== null) {
      window.clearInterval(this.loopTimer);
      this.loopTimer = null;
    }
    if (this.vibeTimer !== null) {
      window.clearInterval(this.vibeTimer);
      this.vibeTimer = null;
    }
    if (typeof navigator !== 'undefined' && 'vibrate' in navigator) {
      navigator.vibrate(0);
    }
    if (this.customAudioEl) {
      this.customAudioEl.pause();
      this.customAudioEl.currentTime = 0;
      this.customAudioEl = null;
    }
    if (this.masterGain) {
      try {
        this.masterGain.disconnect();
      } catch {
        // ignore disconnect errors
      }
      this.masterGain = null;
    }
  }
}

export const alarmAudioEngine = new AlarmAudioEngine();
