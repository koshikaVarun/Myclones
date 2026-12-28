export type SoundType =
  | 'DEFAULT_ALARM'
  | 'SYNTH_SIREN'
  | 'SYNTH_PULSE'
  | 'SYNTH_CHIME'
  | 'CUSTOM_URI';

export type MissionType = 'NONE' | 'MATH' | 'SHAKE' | 'TYPING';

export type MissionDifficulty = 'EASY' | 'MEDIUM' | 'HARD';

export interface Alarm {
  id: string;
  hour: number;
  minute: number;
  label: string;
  enabled: boolean;
  /** 0 = Mon ... 6 = Sun */
  repeatDays: number[];
  soundType: SoundType;
  customSoundName?: string;
  volumePercent: number;
  gradualVolumeSeconds: number;
  vibrate: boolean;
  snoozeEnabled: boolean;
  snoozeDurationMinutes: number;
  maxSnoozeCount: number;
  missionType: MissionType;
  missionDifficulty: MissionDifficulty;
  missionCount: number;
  wakeUpCheckEnabled: boolean;
  wakeUpCheckDelayMinutes: number;
}

export const DAY_LABELS = ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun'] as const;
export const DAY_SHORT = ['M', 'T', 'W', 'T', 'F', 'S', 'S'] as const;

export const SOUND_OPTIONS: { value: SoundType; label: string; detail: string }[] = [
  { value: 'DEFAULT_ALARM', label: 'Default Alarm', detail: 'Crisp double-tone bell loop' },
  { value: 'SYNTH_SIREN', label: 'Synthesized Siren', detail: 'High-urgency sweeping siren' },
  { value: 'SYNTH_PULSE', label: 'Square Pulse', detail: 'Sharp digital buzzer pulse' },
  { value: 'SYNTH_CHIME', label: 'Harmonic Chime', detail: 'Ascending triad sequence' },
];

export const MISSION_LABELS: Record<MissionType, string> = {
  NONE: 'None',
  MATH: 'Math',
  SHAKE: 'Shake',
  TYPING: 'Typing',
};

export const DIFFICULTY_LABELS: Record<MissionDifficulty, string> = {
  EASY: 'Easy',
  MEDIUM: 'Medium',
  HARD: 'Hard',
};

export const TYPING_PHRASES: Record<MissionDifficulty, string[]> = {
  EASY: [
    'I am awake and ready to begin the day.',
    'Good morning, focus on what matters today.',
    'Stand up, drink water, and start moving.',
  ],
  MEDIUM: [
    'Discipline beats motivation when the alarm rings.',
    'Five minutes of sleep is never worth losing the morning.',
    'Clear mind, steady focus, one deliberate step forward.',
  ],
  HARD: [
    'Consistency compounds every quiet morning before the rest of the world wakes up.',
    'Do not negotiate with the snooze button; honor the promise you made last night.',
    'Take ownership of the first hour and the rest of the day follows your direction.',
  ],
};

export interface MathProblem {
  expression: string;
  answer: number;
}

export function generateMathProblem(difficulty: MissionDifficulty): MathProblem {
  const rand = (min: number, max: number) =>
    Math.floor(Math.random() * (max - min + 1)) + min;

  if (difficulty === 'EASY') {
    const a = rand(12, 48);
    const b = rand(11, 38);
    if (Math.random() > 0.5) {
      return { expression: `${a} + ${b}`, answer: a + b };
    }
    const hi = Math.max(a, b);
    const lo = Math.min(a, b);
    return { expression: `${hi} − ${lo}`, answer: hi - lo };
  }

  if (difficulty === 'MEDIUM') {
    const mode = rand(0, 2);
    if (mode === 0) {
      const a = rand(25, 99);
      const b = rand(25, 99);
      return { expression: `${a} + ${b}`, answer: a + b };
    }
    if (mode === 1) {
      const a = rand(60, 140);
      const b = rand(21, 59);
      return { expression: `${a} − ${b}`, answer: a - b };
    }
    const a = rand(6, 12);
    const b = rand(4, 11);
    return { expression: `${a} × ${b}`, answer: a * b };
  }

  const a = rand(7, 15);
  const b = rand(6, 13);
  const c = rand(12, 44);
  if (Math.random() > 0.5) {
    return { expression: `(${a} × ${b}) + ${c}`, answer: a * b + c };
  }
  return { expression: `(${a} × ${b}) − ${c}`, answer: a * b - c };
}

export function defaultMissionCount(type: MissionType, difficulty: MissionDifficulty): number {
  if (type === 'NONE') return 0;
  if (type === 'MATH') {
    return difficulty === 'EASY' ? 2 : difficulty === 'MEDIUM' ? 3 : 4;
  }
  if (type === 'SHAKE') {
    return difficulty === 'EASY' ? 15 : difficulty === 'MEDIUM' ? 30 : 50;
  }
  return difficulty === 'EASY' ? 1 : difficulty === 'MEDIUM' ? 2 : 3;
}

export function defaultAlarms(): Alarm[] {
  return [
    {
      id: 'alarm-weekday-morning',
      hour: 6,
      minute: 30,
      label: 'Morning Run',
      enabled: true,
      repeatDays: [0, 1, 2, 3, 4],
      soundType: 'SYNTH_SIREN',
      volumePercent: 90,
      gradualVolumeSeconds: 15,
      vibrate: true,
      snoozeEnabled: true,
      snoozeDurationMinutes: 5,
      maxSnoozeCount: 2,
      missionType: 'MATH',
      missionDifficulty: 'MEDIUM',
      missionCount: 3,
      wakeUpCheckEnabled: true,
      wakeUpCheckDelayMinutes: 5,
    },
    {
      id: 'alarm-deep-work',
      hour: 7,
      minute: 45,
      label: 'Studio Start',
      enabled: true,
      repeatDays: [0, 1, 2, 3, 4],
      soundType: 'DEFAULT_ALARM',
      volumePercent: 80,
      gradualVolumeSeconds: 10,
      vibrate: true,
      snoozeEnabled: true,
      snoozeDurationMinutes: 5,
      maxSnoozeCount: 1,
      missionType: 'TYPING',
      missionDifficulty: 'EASY',
      missionCount: 1,
      wakeUpCheckEnabled: false,
      wakeUpCheckDelayMinutes: 5,
    },
    {
      id: 'alarm-weekend-reset',
      hour: 8,
      minute: 15,
      label: 'Weekend Reset',
      enabled: false,
      repeatDays: [5, 6],
      soundType: 'SYNTH_CHIME',
      volumePercent: 70,
      gradualVolumeSeconds: 30,
      vibrate: true,
      snoozeEnabled: true,
      snoozeDurationMinutes: 10,
      maxSnoozeCount: 3,
      missionType: 'SHAKE',
      missionDifficulty: 'EASY',
      missionCount: 15,
      wakeUpCheckEnabled: false,
      wakeUpCheckDelayMinutes: 5,
    },
  ];
}

export function formatTime12(hour: number, minute: number): { time: string; period: string } {
  const period = hour < 12 ? 'AM' : 'PM';
  const displayHour = hour === 0 ? 12 : hour > 12 ? hour - 12 : hour;
  return {
    time: `${displayHour}:${String(minute).padStart(2, '0')}`,
    period,
  };
}

export function formatRepeatSummary(repeatDays: number[]): string {
  if (repeatDays.length === 0) return 'Once';
  const sorted = [...repeatDays].sort((a, b) => a - b);
  const key = sorted.join(',');
  if (key === '0,1,2,3,4,5,6') return 'Every day';
  if (key === '0,1,2,3,4') return 'Weekdays';
  if (key === '5,6') return 'Weekends';
  return sorted.map((d) => DAY_LABELS[d]).join(', ');
}

export function jsDayToMonZero(jsDay: number): number {
  return jsDay === 0 ? 6 : jsDay - 1;
}

export function nextTriggerTimeMillis(alarm: Alarm, nowMs: number = Date.now()): number {
  const base = new Date(nowMs);
  base.setSeconds(0, 0);
  base.setHours(alarm.hour, alarm.minute, 0, 0);

  if (alarm.repeatDays.length === 0) {
    if (base.getTime() <= nowMs) {
      base.setDate(base.getDate() + 1);
    }
    return base.getTime();
  }

  for (let offset = 0; offset <= 7; offset++) {
    const candidate = new Date(base.getTime());
    candidate.setDate(base.getDate() + offset);
    const monZero = jsDayToMonZero(candidate.getDay());
    if (alarm.repeatDays.includes(monZero) && candidate.getTime() > nowMs) {
      return candidate.getTime();
    }
  }
  base.setDate(base.getDate() + 1);
  return base.getTime();
}

export function formatCountdown(targetMs: number, nowMs: number = Date.now()): string {
  const diffMin = Math.max(0, Math.floor((targetMs - nowMs) / 60000));
  const days = Math.floor(diffMin / (60 * 24));
  const hours = Math.floor((diffMin % (60 * 24)) / 60);
  const mins = diffMin % 60;
  if (days > 0) return `Alarm in ${days}d ${hours}h ${mins}m`;
  if (hours > 0) return `Alarm in ${hours}h ${mins}m`;
  if (diffMin > 0) return `Alarm in ${mins}m`;
  return 'Alarm in less than 1m';
}

export function createEmptyAlarm(): Alarm {
  return {
    id: `alarm-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
    hour: 7,
    minute: 0,
    label: 'New Alarm',
    enabled: true,
    repeatDays: [0, 1, 2, 3, 4],
    soundType: 'SYNTH_SIREN',
    volumePercent: 90,
    gradualVolumeSeconds: 15,
    vibrate: true,
    snoozeEnabled: true,
    snoozeDurationMinutes: 5,
    maxSnoozeCount: 2,
    missionType: 'MATH',
    missionDifficulty: 'MEDIUM',
    missionCount: 3,
    wakeUpCheckEnabled: true,
    wakeUpCheckDelayMinutes: 5,
  };
}
