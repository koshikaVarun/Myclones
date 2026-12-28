import { useRef } from 'react';
import { Trash2, Upload, Volume2, X } from 'lucide-react';
import {
  Alarm,
  DAY_SHORT,
  DIFFICULTY_LABELS,
  MISSION_LABELS,
  MissionDifficulty,
  MissionType,
  SOUND_OPTIONS,
  defaultMissionCount,
} from '../types/alarm';
import { alarmAudioEngine } from '../audio/alarmAudioEngine';

interface AlarmEditorPanelProps {
  alarm: Alarm;
  isNew: boolean;
  onChange: (next: Alarm) => void;
  onSave: (saved: Alarm) => void;
  onDelete?: () => void;
  onClose?: () => void;
  onTestNow: (alarm: Alarm) => void;
}

export function AlarmEditorPanel({
  alarm,
  isNew,
  onChange,
  onSave,
  onDelete,
  onClose,
  onTestNow,
}: AlarmEditorPanelProps) {
  const fileInputRef = useRef<HTMLInputElement>(null);

  const toggleDay = (idx: number) => {
    const exists = alarm.repeatDays.includes(idx);
    const nextDays = exists
      ? alarm.repeatDays.filter((d) => d !== idx)
      : [...alarm.repeatDays, idx].sort((a, b) => a - b);
    onChange({ ...alarm, repeatDays: nextDays });
  };

  const adjustHour = (delta: number) => {
    onChange({ ...alarm, hour: (alarm.hour + delta + 24) % 24 });
  };

  const adjustMinute = (delta: number) => {
    onChange({ ...alarm, minute: (alarm.minute + delta + 60) % 60 });
  };

  const handleFilePick = (file: File | undefined) => {
    if (!file) return;
    alarmAudioEngine.setCustomFile(file);
    onChange({
      ...alarm,
      soundType: 'CUSTOM_URI',
      customSoundName: file.name,
    });
  };

  const missionMax = alarm.missionType === 'SHAKE' ? 80 : 8;

  return (
    <section className="rounded-2xl border border-[#75508A]/35 bg-[#262526] p-6 transition-colors duration-200">
      <div className="flex items-center justify-between gap-4 pb-5 border-b border-[#75508A]/25">
        <div>
          <h2 className="text-lg font-semibold text-[#F4F2F5]">
            {isNew ? 'Create Alarm' : 'Edit Alarm'}
          </h2>
          <p className="text-xs text-[#A9A1B0] mt-0.5">
            Offline scheduling · Saved directly on this device
          </p>
        </div>
        <div className="flex items-center gap-2">
          {!isNew && onDelete && (
            <button
              type="button"
              onClick={onDelete}
              className="min-h-[40px] px-3 py-2 rounded-lg text-xs font-medium text-[#D9828C] hover:bg-[#D9828C]/10 transition-colors flex items-center gap-1.5 whitespace-nowrap shrink-0 cursor-pointer"
            >
              <Trash2 className="w-4 h-4" />
              Delete
            </button>
          )}
          {onClose && (
            <button
              type="button"
              onClick={onClose}
              aria-label="Close editor"
              className="min-h-[40px] min-w-[40px] rounded-lg flex items-center justify-center text-[#A9A1B0] hover:text-[#F4F2F5] hover:bg-[#2E2534] transition-colors cursor-pointer"
            >
              <X className="w-4 h-4" />
            </button>
          )}
        </div>
      </div>

      <div className="mt-6 space-y-6">
        {/* Time Steppers with Dusty Purple panel accent */}
        <div className="rounded-2xl bg-[#2E2534] border border-[#75508A]/45 py-6 px-4 flex items-center justify-center gap-7">
          <div className="flex flex-col items-center gap-2">
            <button
              type="button"
              onClick={() => adjustHour(1)}
              aria-label="Increase hour"
              className="min-w-[56px] min-h-[40px] rounded-xl bg-[#1B1A1B]/80 border border-[#75508A]/35 hover:border-[#75508A] hover:bg-[#262526] text-[#F4F2F5] font-semibold text-lg transition-colors cursor-pointer"
            >
              +
            </button>
            <span className="font-display text-6xl font-bold tabular-nums text-[#F4F2F5] leading-none py-1">
              {String(alarm.hour).padStart(2, '0')}
            </span>
            <button
              type="button"
              onClick={() => adjustHour(-1)}
              aria-label="Decrease hour"
              className="min-w-[56px] min-h-[40px] rounded-xl bg-[#1B1A1B]/80 border border-[#75508A]/35 hover:border-[#75508A] hover:bg-[#262526] text-[#F4F2F5] font-semibold text-lg transition-colors cursor-pointer"
            >
              −
            </button>
            <span className="text-xs text-[#A9A1B0] mt-0.5">Hour (24h)</span>
          </div>

          <span className="font-display text-5xl font-bold text-[#75508A] pb-7">:</span>

          <div className="flex flex-col items-center gap-2">
            <button
              type="button"
              onClick={() => adjustMinute(1)}
              aria-label="Increase minute"
              className="min-w-[56px] min-h-[40px] rounded-xl bg-[#1B1A1B]/80 border border-[#75508A]/35 hover:border-[#75508A] hover:bg-[#262526] text-[#F4F2F5] font-semibold text-lg transition-colors cursor-pointer"
            >
              +
            </button>
            <span className="font-display text-6xl font-bold tabular-nums text-[#F4F2F5] leading-none py-1">
              {String(alarm.minute).padStart(2, '0')}
            </span>
            <button
              type="button"
              onClick={() => adjustMinute(-1)}
              aria-label="Decrease minute"
              className="min-w-[56px] min-h-[40px] rounded-xl bg-[#1B1A1B]/80 border border-[#75508A]/35 hover:border-[#75508A] hover:bg-[#262526] text-[#F4F2F5] font-semibold text-lg transition-colors cursor-pointer"
            >
              −
            </button>
            <span className="text-xs text-[#A9A1B0] mt-0.5">Minute</span>
          </div>
        </div>

        {/* Label & Repeat Days */}
        <div className="space-y-4">
          <label className="block">
            <span className="text-xs font-medium text-[#A9A1B0]">Alarm Label</span>
            <input
              type="text"
              value={alarm.label}
              onChange={(e) => onChange({ ...alarm, label: e.target.value })}
              placeholder="e.g. Morning Run"
              className="mt-1.5 w-full rounded-xl border border-[#75508A]/35 bg-[#1B1A1B] px-3.5 py-2.5 text-sm text-[#F4F2F5] placeholder:text-[#766e7d] focus:outline-none focus:border-[#75508A] transition-colors"
            />
          </label>

          <div>
            <span className="text-xs font-medium text-[#A9A1B0]">Repeat Days</span>
            <div className="mt-2 grid grid-cols-7 gap-2">
              {DAY_SHORT.map((letter, idx) => {
                const active = alarm.repeatDays.includes(idx);
                return (
                  <button
                    key={idx}
                    type="button"
                    onClick={() => toggleDay(idx)}
                    aria-pressed={active}
                    className={`min-h-[40px] rounded-full text-xs font-semibold transition-all duration-150 cursor-pointer ${
                      active
                        ? 'bg-[#E2B243] text-[#1B1A1B]'
                        : 'bg-[#2E2534] border border-[#75508A]/35 text-[#A9A1B0] hover:text-[#F4F2F5] hover:border-[#75508A]'
                    }`}
                  >
                    {letter}
                  </button>
                );
              })}
            </div>
          </div>
        </div>

        {/* Audio & Vibration */}
        <div className="space-y-3.5 pt-5 border-t border-[#75508A]/25">
          <div className="flex items-center justify-between">
            <span className="text-sm font-semibold text-[#F4F2F5]">Audio & Vibration</span>
            <button
              type="button"
              onClick={() => alarmAudioEngine.preview(alarm.soundType, alarm.volumePercent)}
              className="text-xs font-medium text-[#A9A1B0] hover:text-[#F4F2F5] flex items-center gap-1.5 whitespace-nowrap shrink-0 transition-colors cursor-pointer"
            >
              <Volume2 className="w-3.5 h-3.5 text-[#75508A]" />
              Preview Tone
            </button>
          </div>

          <div className="grid grid-cols-2 gap-2.5">
            {SOUND_OPTIONS.map((opt) => {
              const selected = alarm.soundType === opt.value;
              return (
                <button
                  key={opt.value}
                  type="button"
                  onClick={() => onChange({ ...alarm, soundType: opt.value })}
                  className={`text-left rounded-xl border p-3 transition-colors duration-150 cursor-pointer ${
                    selected
                      ? 'border-[#75508A] bg-[#2E2534] text-[#F4F2F5]'
                      : 'border-[#75508A]/20 bg-[#1B1A1B]/75 text-[#A9A1B0] hover:border-[#75508A]/50 hover:text-[#F4F2F5]'
                  }`}
                >
                  <div className="text-xs font-semibold text-[#F4F2F5]">{opt.label}</div>
                  <div className="text-[11px] text-[#A9A1B0] mt-0.5">{opt.detail}</div>
                </button>
              );
            })}
          </div>

          <input
            ref={fileInputRef}
            type="file"
            accept="audio/*"
            className="hidden"
            onChange={(e) => handleFilePick(e.target.files?.[0])}
          />
          <button
            type="button"
            onClick={() => fileInputRef.current?.click()}
            className={`w-full min-h-[42px] rounded-xl border px-3 py-2 text-xs font-medium flex items-center justify-center gap-2 transition-colors cursor-pointer ${
              alarm.soundType === 'CUSTOM_URI'
                ? 'border-[#75508A] text-[#F4F2F5] bg-[#2E2534]'
                : 'border-[#75508A]/30 text-[#A9A1B0] hover:text-[#F4F2F5] hover:bg-[#2E2534]/50'
            }`}
          >
            <Upload className="w-4 h-4 text-[#75508A]" />
            {alarm.soundType === 'CUSTOM_URI' && alarm.customSoundName
              ? `Custom Audio: ${alarm.customSoundName}`
              : 'Pick Local Audio File'}
          </button>

          <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 pt-1">
            <label className="block">
              <div className="flex justify-between text-xs text-[#A9A1B0] mb-1.5">
                <span>Volume</span>
                <span className="tabular-nums font-medium text-[#F4F2F5]">{alarm.volumePercent}%</span>
              </div>
              <input
                type="range"
                min={20}
                max={100}
                value={alarm.volumePercent}
                onChange={(e) => onChange({ ...alarm, volumePercent: Number(e.target.value) })}
                className="w-full"
              />
            </label>
            <label className="block">
              <div className="flex justify-between text-xs text-[#A9A1B0] mb-1.5">
                <span>Gradual Ramp</span>
                <span className="tabular-nums font-medium text-[#F4F2F5]">{alarm.gradualVolumeSeconds}s</span>
              </div>
              <input
                type="range"
                min={0}
                max={60}
                step={5}
                value={alarm.gradualVolumeSeconds}
                onChange={(e) =>
                  onChange({ ...alarm, gradualVolumeSeconds: Number(e.target.value) })
                }
                className="w-full"
              />
            </label>
          </div>

          <label className="flex items-center justify-between py-1 cursor-pointer">
            <span className="text-sm text-[#F4F2F5]">Vibrate while ringing</span>
            <input
              type="checkbox"
              checked={alarm.vibrate}
              onChange={(e) => onChange({ ...alarm, vibrate: e.target.checked })}
              className="w-5 h-5 accent-[#75508A] cursor-pointer"
            />
          </label>
        </div>

        {/* Mission Settings */}
        <div className="space-y-3.5 pt-5 border-t border-[#75508A]/25">
          <span className="block text-sm font-semibold text-[#F4F2F5]">Wake-Up Mission</span>
          <div className="grid grid-cols-4 gap-1.5 p-1 bg-[#1B1A1B] rounded-xl border border-[#75508A]/25">
            {(['NONE', 'MATH', 'SHAKE', 'TYPING'] as MissionType[]).map((type) => {
              const selected = alarm.missionType === type;
              return (
                <button
                  key={type}
                  type="button"
                  onClick={() =>
                    onChange({
                      ...alarm,
                      missionType: type,
                      missionCount: defaultMissionCount(type, alarm.missionDifficulty),
                    })
                  }
                  className={`min-h-[38px] rounded-lg text-xs font-semibold transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                    selected
                      ? 'bg-[#75508A] text-[#F4F2F5]'
                      : 'text-[#A9A1B0] hover:text-[#F4F2F5]'
                  }`}
                >
                  {MISSION_LABELS[type]}
                </button>
              );
            })}
          </div>

          {alarm.missionType !== 'NONE' && (
            <>
              <div className="grid grid-cols-3 gap-2">
                {(['EASY', 'MEDIUM', 'HARD'] as MissionDifficulty[]).map((diff) => {
                  const selected = alarm.missionDifficulty === diff;
                  return (
                    <button
                      key={diff}
                      type="button"
                      onClick={() =>
                        onChange({
                          ...alarm,
                          missionDifficulty: diff,
                          missionCount: defaultMissionCount(alarm.missionType, diff),
                        })
                      }
                      className={`min-h-[38px] rounded-xl border text-xs font-semibold transition-colors cursor-pointer ${
                        selected
                          ? 'border-[#75508A] bg-[#2E2534] text-[#F4F2F5]'
                          : 'border-[#75508A]/25 text-[#A9A1B0] hover:border-[#75508A]/60 hover:text-[#F4F2F5]'
                      }`}
                    >
                      {DIFFICULTY_LABELS[diff]}
                    </button>
                  );
                })}
              </div>

              <label className="block pt-1">
                <div className="flex justify-between text-xs text-[#A9A1B0] mb-1.5">
                  <span>
                    {alarm.missionType === 'SHAKE'
                      ? 'Required Shakes'
                      : alarm.missionType === 'TYPING'
                      ? 'Required Phrases'
                      : 'Required Problems'}
                  </span>
                  <span className="tabular-nums font-semibold text-[#F4F2F5]">
                    {alarm.missionCount}
                  </span>
                </div>
                <input
                  type="range"
                  min={alarm.missionType === 'SHAKE' ? 5 : 1}
                  max={missionMax}
                  step={alarm.missionType === 'SHAKE' ? 5 : 1}
                  value={Math.min(
                    missionMax,
                    Math.max(alarm.missionType === 'SHAKE' ? 5 : 1, alarm.missionCount)
                  )}
                  onChange={(e) => onChange({ ...alarm, missionCount: Number(e.target.value) })}
                  className="w-full"
                />
              </label>
            </>
          )}
        </div>

        {/* Snooze & Wake-Up Check */}
        <div className="space-y-3 pt-5 border-t border-[#75508A]/25">
          <span className="block text-sm font-semibold text-[#F4F2F5]">Snooze & Wake-Up Check</span>
          <label className="flex items-center justify-between py-1 cursor-pointer">
            <span className="text-sm text-[#F4F2F5]">Allow snooze</span>
            <input
              type="checkbox"
              checked={alarm.snoozeEnabled}
              onChange={(e) => onChange({ ...alarm, snoozeEnabled: e.target.checked })}
              className="w-5 h-5 accent-[#75508A] cursor-pointer"
            />
          </label>
          {alarm.snoozeEnabled && (
            <div className="grid grid-cols-2 gap-4">
              <label className="block">
                <div className="flex justify-between text-xs text-[#A9A1B0] mb-1">
                  <span>Duration</span>
                  <span className="tabular-nums text-[#F4F2F5]">{alarm.snoozeDurationMinutes}m</span>
                </div>
                <input
                  type="range"
                  min={1}
                  max={15}
                  value={alarm.snoozeDurationMinutes}
                  onChange={(e) =>
                    onChange({ ...alarm, snoozeDurationMinutes: Number(e.target.value) })
                  }
                  className="w-full"
                />
              </label>
              <label className="block">
                <div className="flex justify-between text-xs text-[#A9A1B0] mb-1">
                  <span>Max Snoozes</span>
                  <span className="tabular-nums text-[#F4F2F5]">{alarm.maxSnoozeCount}</span>
                </div>
                <input
                  type="range"
                  min={1}
                  max={5}
                  value={alarm.maxSnoozeCount}
                  onChange={(e) => onChange({ ...alarm, maxSnoozeCount: Number(e.target.value) })}
                  className="w-full"
                />
              </label>
            </div>
          )}

          <label className="flex items-center justify-between py-1 cursor-pointer">
            <div>
              <div className="text-sm text-[#F4F2F5]">Wake-Up Check after dismissal</div>
              <div className="text-xs text-[#A9A1B0]">
                Prompts “I'm Awake” for 60s after {alarm.wakeUpCheckDelayMinutes} min
              </div>
            </div>
            <input
              type="checkbox"
              checked={alarm.wakeUpCheckEnabled}
              onChange={(e) => onChange({ ...alarm, wakeUpCheckEnabled: e.target.checked })}
              className="w-5 h-5 accent-[#75508A] cursor-pointer"
            />
          </label>
        </div>

        {/* Actions: single Gold primary CTA */}
        <div className="flex flex-col sm:flex-row gap-2.5 pt-2">
          <button
            type="button"
            onClick={() => onSave({ ...alarm, enabled: true })}
            className="flex-1 min-h-[48px] rounded-xl bg-[#E2B243] hover:bg-[#ecc25c] text-[#1B1A1B] text-sm font-bold transition-colors cursor-pointer"
          >
            Save Alarm
          </button>
          <button
            type="button"
            onClick={() => onTestNow(alarm)}
            className="sm:w-auto min-h-[48px] px-5 rounded-xl border border-[#75508A]/55 bg-[#2E2534]/50 text-[#F4F2F5] hover:bg-[#2E2534] hover:border-[#75508A] text-sm font-medium transition-colors whitespace-nowrap shrink-0 cursor-pointer"
          >
            Ring Now
          </button>
        </div>
      </div>
    </section>
  );
}
