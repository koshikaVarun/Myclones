import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Plus, Trash2, Play, RotateCcw } from 'lucide-react';
import {
  Alarm,
  DIFFICULTY_LABELS,
  MISSION_LABELS,
  MissionDifficulty,
  MissionType,
  SOUND_OPTIONS,
  createEmptyAlarm,
  defaultAlarms,
  defaultMissionCount,
  formatCountdown,
  formatRepeatSummary,
  formatTime12,
  nextTriggerTimeMillis,
} from './types/alarm';
import { alarmAudioEngine } from './audio/alarmAudioEngine';
import { AlarmEditorPanel } from './components/AlarmEditorPanel';
import { RingingOverlay } from './components/RingingOverlay';
import { MissionRunner } from './components/MissionRunner';
import { PermissionsPanel } from './components/PermissionsPanel';
import { WakeUpCheckBanner } from './components/WakeUpCheckBanner';

type TabKey = 'alarms' | 'missions' | 'reliability';

const STORAGE_KEY = 'wakey_alarms_v1';
const LEGACY_STORAGE_KEY = 'wakelock_alarms_v1';

function loadStoredAlarms(): Alarm[] {
  try {
    const raw =
      localStorage.getItem(STORAGE_KEY) ?? localStorage.getItem(LEGACY_STORAGE_KEY);
    if (!raw) return defaultAlarms();
    const parsed = JSON.parse(raw) as Alarm[];
    return Array.isArray(parsed) && parsed.length > 0 ? parsed : defaultAlarms();
  } catch {
    return defaultAlarms();
  }
}

interface ActiveRingState {
  alarm: Alarm;
  snoozesUsed: number;
  isTest: boolean;
}

interface WakeUpCheckState {
  alarm: Alarm;
  mode: 'waiting' | 'active';
  secondsLeft: number;
}

export default function App() {
  const [tab, setTab] = useState<TabKey>('alarms');
  const [alarms, setAlarms] = useState<Alarm[]>(loadStoredAlarms);
  const [selectedId, setSelectedId] = useState<string | null>(
    () => loadStoredAlarms()[0]?.id ?? null
  );
  const [editorDraft, setEditorDraft] = useState<Alarm>(
    () => loadStoredAlarms()[0] ?? createEmptyAlarm()
  );
  const [isCreatingNew, setIsCreatingNew] = useState(false);

  const [now, setNow] = useState(() => new Date());
  const [testCountdown, setTestCountdown] = useState<number | null>(null);
  const [activeRing, setActiveRing] = useState<ActiveRingState | null>(null);
  const [snoozesUsedMap, setSnoozesUsedMap] = useState<Record<string, number>>({});
  const [snoozeTargets, setSnoozeTargets] = useState<Record<string, number>>({});
  const [wakeUpCheck, setWakeUpCheck] = useState<WakeUpCheckState | null>(null);
  const lastFiredMinuteRef = useRef<string>('');

  // Missions sandbox state
  const [sandboxType, setSandboxType] = useState<MissionType>('MATH');
  const [sandboxDiff, setSandboxDiff] = useState<MissionDifficulty>('MEDIUM');
  const [sandboxKey, setSandboxKey] = useState(0);
  const [sandboxDone, setSandboxDone] = useState(false);

  useEffect(() => {
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(alarms));
    } catch {
      // Ignore storage quota issues
    }
  }, [alarms]);

  const startRinging = useCallback(
    (alarm: Alarm, isTest: boolean, overrideSnoozesUsed?: number) => {
      alarmAudioEngine.start({
        soundType: alarm.soundType,
        volumePercent: alarm.volumePercent,
        gradualVolumeSeconds: alarm.gradualVolumeSeconds,
        vibrate: alarm.vibrate,
      });
      setActiveRing({
        alarm,
        snoozesUsed: overrideSnoozesUsed ?? snoozesUsedMap[alarm.id] ?? 0,
        isTest,
      });
    },
    [snoozesUsedMap]
  );

  // Live clock + alarm trigger check
  useEffect(() => {
    const id = window.setInterval(() => {
      const current = new Date();
      setNow(current);

      if (activeRing) return;

      const nowMs = current.getTime();
      for (const [alarmId, targetMs] of Object.entries(snoozeTargets)) {
        if (nowMs >= targetMs) {
          const alarm = alarms.find((a) => a.id === alarmId);
          setSnoozeTargets((prev) => {
            const next = { ...prev };
            delete next[alarmId];
            return next;
          });
          if (alarm) {
            startRinging(alarm, false);
            return;
          }
        }
      }

      const minuteKey = `${current.getFullYear()}-${current.getMonth()}-${current.getDate()}-${current.getHours()}-${current.getMinutes()}`;
      if (current.getSeconds() === 0 && lastFiredMinuteRef.current !== minuteKey) {
        const jsDay = current.getDay();
        const monZero = jsDay === 0 ? 6 : jsDay - 1;
        const due = alarms.find(
          (a) =>
            a.enabled &&
            a.hour === current.getHours() &&
            a.minute === current.getMinutes() &&
            (a.repeatDays.length === 0 || a.repeatDays.includes(monZero))
        );
        if (due) {
          lastFiredMinuteRef.current = minuteKey;
          startRinging(due, false, 0);
        }
      }
    }, 1000);
    return () => window.clearInterval(id);
  }, [activeRing, alarms, snoozeTargets, startRinging]);

  // Test Alarm 5-second countdown
  useEffect(() => {
    if (testCountdown === null) return;
    if (testCountdown <= 0) {
      setTestCountdown(null);
      const target =
        alarms.find((a) => a.id === selectedId) ??
        alarms[0] ??
        defaultAlarms()[0];
      startRinging(target, true, 0);
      return;
    }
    const id = window.setTimeout(
      () => setTestCountdown((prev) => (prev === null ? null : prev - 1)),
      1000
    );
    return () => window.clearTimeout(id);
  }, [alarms, selectedId, startRinging, testCountdown]);

  const handleStartTestAlarm = () => {
    alarmAudioEngine.unlock();
    if (testCountdown !== null) {
      setTestCountdown(null);
      return;
    }
    setTestCountdown(5);
  };

  const handleSelectAlarm = (alarm: Alarm) => {
    setSelectedId(alarm.id);
    setEditorDraft(alarm);
    setIsCreatingNew(false);
  };

  const handleNewAlarm = () => {
    const fresh = createEmptyAlarm();
    setSelectedId(null);
    setEditorDraft(fresh);
    setIsCreatingNew(true);
    setTab('alarms');
  };

  const handleSaveAlarm = (saved: Alarm) => {
    setAlarms((prev) => {
      const exists = prev.some((a) => a.id === saved.id);
      const next = exists
        ? prev.map((a) => (a.id === saved.id ? saved : a))
        : [...prev, saved];
      return next.sort((a, b) => a.hour * 60 + a.minute - (b.hour * 60 + b.minute));
    });
    setSelectedId(saved.id);
    setEditorDraft(saved);
    setIsCreatingNew(false);
  };

  const handleToggleAlarm = (id: string) => {
    setAlarms((prev) =>
      prev.map((a) => (a.id === id ? { ...a, enabled: !a.enabled } : a))
    );
    if (editorDraft.id === id) {
      setEditorDraft((prev) => ({ ...prev, enabled: !prev.enabled }));
    }
  };

  const handleDeleteAlarm = (id: string) => {
    setAlarms((prev) => {
      const next = prev.filter((a) => a.id !== id);
      if (selectedId === id) {
        if (next[0]) {
          setSelectedId(next[0].id);
          setEditorDraft(next[0]);
          setIsCreatingNew(false);
        } else {
          setSelectedId(null);
          setEditorDraft(createEmptyAlarm());
          setIsCreatingNew(true);
        }
      }
      return next;
    });
  };

  const handleSnoozeActive = () => {
    if (!activeRing) return;
    alarmAudioEngine.stop();
    const { alarm, snoozesUsed } = activeRing;
    setSnoozesUsedMap((prev) => ({ ...prev, [alarm.id]: snoozesUsed + 1 }));
    setSnoozeTargets((prev) => ({
      ...prev,
      [alarm.id]: Date.now() + alarm.snoozeDurationMinutes * 60_000,
    }));
    setActiveRing(null);
  };

  const handleCompleteActive = () => {
    if (!activeRing) return;
    alarmAudioEngine.stop();
    const { alarm, isTest } = activeRing;
    setSnoozesUsedMap((prev) => {
      const next = { ...prev };
      delete next[alarm.id];
      return next;
    });
    if (!isTest && alarm.repeatDays.length === 0) {
      setAlarms((prev) =>
        prev.map((a) => (a.id === alarm.id ? { ...a, enabled: false } : a))
      );
    }
    setActiveRing(null);
    if (alarm.wakeUpCheckEnabled) {
      setWakeUpCheck({
        alarm,
        mode: 'waiting',
        secondsLeft: alarm.wakeUpCheckDelayMinutes * 60,
      });
    }
  };

  const nextTriggerMs = useMemo(() => {
    const enabled = alarms.filter((a) => a.enabled);
    if (enabled.length === 0) return null;
    const nowMs = now.getTime();
    return Math.min(...enabled.map((a) => nextTriggerTimeMillis(a, nowMs)));
  }, [alarms, now]);

  const liveClock = now.toLocaleTimeString([], {
    hour: '2-digit',
    minute: '2-digit',
    second: '2-digit',
    hour12: false,
  });

  const liveDate = now.toLocaleDateString([], {
    weekday: 'long',
    month: 'short',
    day: 'numeric',
  });

  const navItems: { key: TabKey; label: string }[] = [
    { key: 'alarms', label: 'Alarms' },
    { key: 'missions', label: 'Missions' },
    { key: 'reliability', label: 'Reliability' },
  ];

  const getSoundLabel = (alarm: Alarm) => {
    if (alarm.soundType === 'CUSTOM_URI') return alarm.customSoundName ?? 'Local Audio';
    return SOUND_OPTIONS.find((s) => s.value === alarm.soundType)?.label ?? 'Default Alarm';
  };

  return (
    <div className="min-h-screen bg-[#1B1A1B] text-[#F4F2F5] flex flex-col">
      {/* Minimal single-row Top Navigation Bar */}
      <header className="sticky top-0 z-30 border-b border-[#75508A]/25 bg-[#1B1A1B]/95 backdrop-blur-md">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 h-16 grid grid-cols-2 md:grid-cols-3 items-center gap-4">
          <div className="flex items-center">
            <button
              type="button"
              onClick={() => setTab('alarms')}
              className="font-display text-2xl font-bold tracking-wide text-[#F4F2F5] whitespace-nowrap shrink-0 cursor-pointer"
            >
              Wakey
            </button>
          </div>

          <nav
            aria-label="Primary"
            className="hidden md:flex items-center justify-center gap-8 text-sm font-medium"
          >
            {navItems.map((item) => {
              const active = tab === item.key;
              return (
                <button
                  key={item.key}
                  type="button"
                  onClick={() => setTab(item.key)}
                  className={`py-1.5 border-b-2 transition-colors duration-150 whitespace-nowrap shrink-0 cursor-pointer ${
                    active
                      ? 'border-[#E2B243] text-[#F4F2F5]'
                      : 'border-transparent text-[#A9A1B0] hover:text-[#F4F2F5]'
                  }`}
                >
                  {item.label}
                </button>
              );
            })}
          </nav>

          <div className="flex items-center justify-end">
            <button
              type="button"
              onClick={handleStartTestAlarm}
              className="min-h-[38px] px-5 rounded-full bg-[#E2B243] hover:bg-[#ecc25c] text-[#1B1A1B] text-xs font-bold whitespace-nowrap shrink-0 transition-colors cursor-pointer"
            >
              {testCountdown !== null ? `Cancel (${testCountdown}s)` : 'Test Alarm (5s)'}
            </button>
          </div>
        </div>

        {/* Compact mobile tab strip */}
        <div className="md:hidden border-t border-[#75508A]/20 px-4 flex items-center justify-center gap-8">
          {navItems.map((item) => {
            const active = tab === item.key;
            return (
              <button
                key={item.key}
                type="button"
                onClick={() => setTab(item.key)}
                className={`py-2.5 text-xs font-medium border-b-2 transition-colors whitespace-nowrap shrink-0 cursor-pointer ${
                  active ? 'border-[#E2B243] text-[#F4F2F5]' : 'border-transparent text-[#A9A1B0]'
                }`}
              >
                {item.label}
              </button>
            );
          })}
        </div>
      </header>

      <main className="flex-1 max-w-7xl w-full mx-auto px-4 sm:px-6 py-8 sm:py-10">
        {wakeUpCheck && (
          <WakeUpCheckBanner
            alarmLabel={wakeUpCheck.alarm.label || 'Alarm'}
            mode={wakeUpCheck.mode}
            secondsLeft={wakeUpCheck.secondsLeft}
            onConfirmAwake={() => setWakeUpCheck(null)}
            onTriggerNow={() =>
              setWakeUpCheck((prev) =>
                prev ? { ...prev, mode: 'active', secondsLeft: 60 } : null
              )
            }
            onExpired={() => {
              const target = wakeUpCheck.alarm;
              setWakeUpCheck(null);
              startRinging(target, false, target.maxSnoozeCount);
            }}
          />
        )}

        {tab === 'alarms' && (
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-8 items-start">
            {/* Left column: Hero Clock + Alarm Cards */}
            <div className="lg:col-span-7 space-y-6">
              <div className="pb-7 border-b border-[#75508A]/25 flex flex-col sm:flex-row sm:items-end justify-between gap-5">
                <div>
                  <p className="text-sm text-[#A9A1B0]">{liveDate}</p>
                  <div className="font-display text-7xl sm:text-8xl font-bold text-[#F4F2F5] leading-none tabular-nums mt-1.5 tracking-tight">
                    {liveClock}
                  </div>
                  <p className="text-sm font-medium mt-3">
                    {nextTriggerMs !== null ? (
                      <span className="text-[#A9A1B0]">
                        {formatCountdown(nextTriggerMs, now.getTime())}
                      </span>
                    ) : (
                      <span className="text-[#A9A1B0]/75">No active alarms scheduled</span>
                    )}
                  </p>
                </div>

                <button
                  type="button"
                  onClick={handleNewAlarm}
                  className="min-h-[44px] px-5 rounded-xl border border-[#75508A] bg-[#2E2534]/50 hover:bg-[#2E2534] hover:border-[#E2B243]/70 text-sm font-semibold text-[#F4F2F5] flex items-center justify-center gap-2 whitespace-nowrap shrink-0 transition-colors cursor-pointer"
                >
                  <Plus className="w-4 h-4" />
                  New Alarm
                </button>
              </div>

              {alarms.length === 0 ? (
                <div className="rounded-2xl border border-[#75508A]/30 bg-[#262526] p-10 text-center">
                  <p className="text-base font-medium text-[#F4F2F5]">No alarms yet</p>
                  <p className="text-sm text-[#A9A1B0] mt-1">
                    Create your first alarm with a wake-up mission.
                  </p>
                  <button
                    type="button"
                    onClick={handleNewAlarm}
                    className="mt-5 min-h-[44px] px-5 rounded-xl bg-[#E2B243] hover:bg-[#ecc25c] text-[#1B1A1B] text-sm font-bold transition-colors cursor-pointer"
                  >
                    Create Alarm
                  </button>
                </div>
              ) : (
                <div className="space-y-3.5">
                  {alarms.map((alarm) => {
                    const { time, period } = formatTime12(alarm.hour, alarm.minute);
                    const isSelected = !isCreatingNew && selectedId === alarm.id;
                    const missionMeta =
                      alarm.missionType === 'NONE'
                        ? 'No mission'
                        : `${MISSION_LABELS[alarm.missionType]} · ${DIFFICULTY_LABELS[alarm.missionDifficulty]} (${alarm.missionCount})`;
                    const isSnoozed = Boolean(snoozeTargets[alarm.id]);

                    return (
                      <div
                        key={alarm.id}
                        onClick={() => handleSelectAlarm(alarm)}
                        role="button"
                        tabIndex={0}
                        onKeyDown={(e) => {
                          if (e.key === 'Enter' || e.key === ' ') handleSelectAlarm(alarm);
                        }}
                        className={`rounded-2xl border p-5 sm:p-6 transition-all duration-200 cursor-pointer ${
                          alarm.enabled
                            ? isSelected
                              ? 'border-[#75508A] bg-[#2E2534]'
                              : 'border-[#75508A]/45 bg-[#2E2534]/55 hover:border-[#75508A]/80'
                            : isSelected
                            ? 'border-[#75508A]/45 bg-[#262526]'
                            : 'border-[#75508A]/15 bg-[#262526]/70 hover:border-[#75508A]/35'
                        }`}
                      >
                        <div className="flex items-start justify-between gap-4">
                          <div className="flex items-baseline gap-2">
                            <span
                              className={`font-display text-5xl font-bold leading-none tabular-nums transition-colors ${
                                alarm.enabled ? 'text-[#F4F2F5]' : 'text-[#736b7a]'
                              }`}
                            >
                              {time}
                            </span>
                            <span
                              className={`font-display text-xl font-semibold transition-colors ${
                                alarm.enabled ? 'text-[#A9A1B0]' : 'text-[#625a69]'
                              }`}
                            >
                              {period}
                            </span>
                          </div>

                          <div
                            className="flex items-center gap-2 shrink-0"
                            onClick={(e) => e.stopPropagation()}
                          >
                            <button
                              type="button"
                              aria-label={alarm.enabled ? 'Disable alarm' : 'Enable alarm'}
                              aria-pressed={alarm.enabled}
                              onClick={() => handleToggleAlarm(alarm.id)}
                              className={`relative w-12 h-7 rounded-full transition-colors duration-200 cursor-pointer ${
                                alarm.enabled
                                  ? 'bg-[#E2B243]'
                                  : 'bg-[#1B1A1B] border border-[#75508A]/35'
                              }`}
                            >
                              <span
                                className={`absolute top-1 left-1 w-5 h-5 rounded-full transition-transform duration-200 ${
                                  alarm.enabled
                                    ? 'translate-x-5 bg-[#1B1A1B]'
                                    : 'translate-x-0 bg-[#A9A1B0]'
                                }`}
                              />
                            </button>
                            <button
                              type="button"
                              aria-label={`Preview ${alarm.label}`}
                              onClick={() => {
                                alarmAudioEngine.unlock();
                                startRinging(alarm, true, 0);
                              }}
                              className="min-w-[36px] min-h-[36px] rounded-lg flex items-center justify-center text-[#A9A1B0] hover:text-[#F4F2F5] hover:bg-[#1B1A1B]/50 transition-colors cursor-pointer"
                            >
                              <Play className="w-4 h-4" />
                            </button>
                            <button
                              type="button"
                              aria-label={`Delete ${alarm.label}`}
                              onClick={() => handleDeleteAlarm(alarm.id)}
                              className="min-w-[36px] min-h-[36px] rounded-lg flex items-center justify-center text-[#A9A1B0] hover:text-[#E38593] hover:bg-[#E38593]/10 transition-colors cursor-pointer"
                            >
                              <Trash2 className="w-4 h-4" />
                            </button>
                          </div>
                        </div>

                        <div className="mt-3 flex flex-wrap items-center gap-x-2 gap-y-1 text-sm">
                          <span
                            className={`font-medium ${
                              alarm.enabled ? 'text-[#F4F2F5]' : 'text-[#A9A1B0]'
                            }`}
                          >
                            {alarm.label || 'Alarm'}
                          </span>
                          {isSnoozed && (
                            <span className="text-xs text-[#E2B243] font-medium">
                              · Snoozed
                            </span>
                          )}
                        </div>
                        <div className="mt-1 text-xs text-[#A9A1B0]">
                          {formatRepeatSummary(alarm.repeatDays)} · {missionMeta} ·{' '}
                          {getSoundLabel(alarm)}
                        </div>
                      </div>
                    );
                  })}
                </div>
              )}

              <div className="pt-1 text-xs text-[#A9A1B0] flex flex-wrap items-center gap-x-3 gap-y-1">
                <span>Works offline</span>
                <span aria-hidden="true">·</span>
                <span>Ad-free</span>
                <span aria-hidden="true">·</span>
                <span>Zero tracking</span>
              </div>
            </div>

            {/* Right column: Edit Alarm Panel */}
            <div className="lg:col-span-5 lg:sticky lg:top-24">
              <AlarmEditorPanel
                alarm={editorDraft}
                isNew={isCreatingNew}
                onChange={setEditorDraft}
                onSave={handleSaveAlarm}
                onDelete={
                  !isCreatingNew && selectedId
                    ? () => handleDeleteAlarm(selectedId)
                    : undefined
                }
                onTestNow={(target) => {
                  alarmAudioEngine.unlock();
                  startRinging(target, true, 0);
                }}
              />
            </div>
          </div>
        )}

        {tab === 'missions' && (
          <div className="space-y-8">
            <div className="flex flex-col sm:flex-row sm:items-end justify-between gap-4">
              <div>
                <h2 className="text-2xl font-semibold text-[#F4F2F5]">Missions</h2>
                <p className="text-sm text-[#A9A1B0] mt-1">
                  Try Math, Shake, and Typing wake-up challenges before setting them on an alarm.
                </p>
              </div>
              <button
                type="button"
                onClick={() => {
                  setSandboxDone(false);
                  setSandboxKey((k) => k + 1);
                }}
                className="min-h-[40px] px-4 rounded-xl border border-[#75508A]/45 bg-[#2E2534]/40 text-xs font-medium text-[#F4F2F5] hover:bg-[#2E2534] flex items-center gap-2 self-start sm:self-auto transition-colors cursor-pointer"
              >
                <RotateCcw className="w-3.5 h-3.5" />
                Reset Mission
              </button>
            </div>

            <div className="flex flex-wrap items-center gap-3">
              <div className="flex items-center gap-1 p-1 rounded-xl bg-[#262526] border border-[#75508A]/30">
                {(['MATH', 'SHAKE', 'TYPING'] as MissionType[]).map((t) => (
                  <button
                    key={t}
                    type="button"
                    onClick={() => {
                      setSandboxType(t);
                      setSandboxDone(false);
                      setSandboxKey((k) => k + 1);
                    }}
                    className={`min-h-[38px] px-4 rounded-lg text-xs font-semibold transition-colors cursor-pointer ${
                      sandboxType === t
                        ? 'bg-[#75508A] text-[#F4F2F5]'
                        : 'text-[#A9A1B0] hover:text-[#F4F2F5]'
                    }`}
                  >
                    {MISSION_LABELS[t]}
                  </button>
                ))}
              </div>
              <div className="flex items-center gap-1 p-1 rounded-xl bg-[#262526] border border-[#75508A]/30">
                {(['EASY', 'MEDIUM', 'HARD'] as MissionDifficulty[]).map((d) => (
                  <button
                    key={d}
                    type="button"
                    onClick={() => {
                      setSandboxDiff(d);
                      setSandboxDone(false);
                      setSandboxKey((k) => k + 1);
                    }}
                    className={`min-h-[38px] px-3.5 rounded-lg text-xs font-semibold transition-colors cursor-pointer ${
                      sandboxDiff === d
                        ? 'bg-[#2E2534] text-[#F4F2F5] border border-[#75508A]/50'
                        : 'text-[#A9A1B0] hover:text-[#F4F2F5]'
                    }`}
                  >
                    {DIFFICULTY_LABELS[d]}
                  </button>
                ))}
              </div>
            </div>

            <div className="rounded-2xl border border-[#75508A]/35 bg-[#262526] p-6 sm:p-10">
              {sandboxDone ? (
                <div className="text-center py-10 space-y-3">
                  <p className="font-display text-4xl font-bold text-[#F4F2F5]">
                    Mission Complete
                  </p>
                  <p className="text-sm text-[#A9A1B0]">
                    Your alarm would now silence and schedule your Wake-Up Check if enabled.
                  </p>
                  <button
                    type="button"
                    onClick={() => {
                      setSandboxDone(false);
                      setSandboxKey((k) => k + 1);
                    }}
                    className="mt-2 min-h-[44px] px-6 rounded-xl bg-[#E2B243] hover:bg-[#ecc25c] text-[#1B1A1B] text-sm font-bold transition-colors cursor-pointer"
                  >
                    Try Again
                  </button>
                </div>
              ) : (
                <MissionRunner
                  key={`${sandboxType}-${sandboxDiff}-${sandboxKey}`}
                  missionType={sandboxType}
                  difficulty={sandboxDiff}
                  targetCount={defaultMissionCount(sandboxType, sandboxDiff)}
                  onComplete={() => setSandboxDone(true)}
                  sandbox
                />
              )}
            </div>
          </div>
        )}

        {tab === 'reliability' && <PermissionsPanel />}
      </main>

      {activeRing && (
        <RingingOverlay
          alarm={activeRing.alarm}
          snoozesRemaining={Math.max(
            0,
            activeRing.alarm.maxSnoozeCount - activeRing.snoozesUsed
          )}
          isTest={activeRing.isTest}
          onSnooze={handleSnoozeActive}
          onComplete={handleCompleteActive}
        />
      )}
    </div>
  );
}
