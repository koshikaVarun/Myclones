import { useEffect, useState } from 'react';
import { AlarmClock, Lock } from 'lucide-react';
import { Alarm, MISSION_LABELS } from '../types/alarm';
import { MissionRunner } from './MissionRunner';

interface RingingOverlayProps {
  alarm: Alarm;
  snoozesRemaining: number;
  isTest: boolean;
  onSnooze: () => void;
  onComplete: () => void;
}

export function RingingOverlay({
  alarm,
  snoozesRemaining,
  isTest,
  onSnooze,
  onComplete,
}: RingingOverlayProps) {
  const [stage, setStage] = useState<'ringing' | 'mission'>('ringing');
  const [now, setNow] = useState(() => new Date());
  const [backNotice, setBackNotice] = useState(false);

  useEffect(() => {
    const timer = window.setInterval(() => setNow(new Date()), 1000);
    return () => window.clearInterval(timer);
  }, []);

  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.key === 'Escape') {
        e.preventDefault();
        setBackNotice(true);
        window.setTimeout(() => setBackNotice(false), 1800);
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, []);

  const clockStr = now.toLocaleTimeString([], {
    hour: '2-digit',
    minute: '2-digit',
    hour12: false,
  });

  return (
    <div
      role="dialog"
      aria-modal="true"
      aria-label="Alarm ringing"
      className="fixed inset-0 z-50 bg-[#1B1A1B] flex flex-col justify-between px-6 py-10 overflow-y-auto transition-opacity duration-200"
    >
      <div className="flex items-center justify-between max-w-2xl w-full mx-auto text-xs text-[#A9A1B0]">
        <span className="font-medium text-[#F4F2F5]">
          {isTest ? 'Test Alarm Ringing' : 'Alarm Ringing'}
        </span>
        <span className="flex items-center gap-1.5">
          <Lock className="w-3.5 h-3.5 text-[#75508A]" />
          {backNotice ? 'Dismiss blocked — complete the mission' : 'Mission required to silence'}
        </span>
      </div>

      {stage === 'ringing' ? (
        <>
          <div className="flex flex-col items-center justify-center my-auto py-8 text-center">
            <div className="font-display text-8xl sm:text-[9.5rem] font-bold text-[#F4F2F5] leading-none tabular-nums">
              {clockStr}
            </div>
            <p className="text-xl text-[#A9A1B0] mt-3 font-medium">
              {alarm.label || 'Wake Up'}
            </p>
            <div className="relative mt-12 w-40 h-40 flex items-center justify-center">
              <div className="absolute inset-0 rounded-full border-2 border-[#E2B243]/50 bg-[#2E2534]/70 animate-wake-pulse" />
              <div className="relative w-24 h-24 rounded-full bg-[#2E2534] border-2 border-[#E2B243] text-[#E2B243] flex items-center justify-center">
                <AlarmClock className="w-11 h-11" />
              </div>
            </div>
          </div>

          <div className="max-w-md w-full mx-auto space-y-3">
            {alarm.snoozeEnabled && snoozesRemaining > 0 && (
              <button
                type="button"
                onClick={onSnooze}
                className="w-full min-h-[54px] rounded-xl border border-[#75508A]/55 bg-[#2E2534]/40 text-[#F4F2F5] hover:bg-[#2E2534] hover:border-[#75508A] font-medium text-sm transition-colors cursor-pointer"
              >
                Snooze {alarm.snoozeDurationMinutes}m ({snoozesRemaining} left)
              </button>
            )}
            <button
              type="button"
              onClick={() => {
                if (alarm.missionType === 'NONE') {
                  onComplete();
                } else {
                  setStage('mission');
                }
              }}
              className="w-full min-h-[60px] rounded-xl bg-[#E2B243] hover:bg-[#ecc25c] text-[#1B1A1B] font-bold text-base transition-colors cursor-pointer"
            >
              {alarm.missionType === 'NONE'
                ? 'Dismiss Alarm'
                : `Start ${MISSION_LABELS[alarm.missionType]} Mission`}
            </button>
          </div>
        </>
      ) : (
        <div className="my-auto py-8 w-full">
          <MissionRunner
            missionType={alarm.missionType}
            difficulty={alarm.missionDifficulty}
            targetCount={alarm.missionCount}
            onComplete={onComplete}
          />
          <div className="mt-6 text-center">
            <button
              type="button"
              onClick={() => setStage('ringing')}
              className="text-xs text-[#A9A1B0] hover:text-[#F4F2F5] underline underline-offset-4 transition-colors cursor-pointer"
            >
              Back to ringing screen
            </button>
          </div>
        </div>
      )}
    </div>
  );
}
