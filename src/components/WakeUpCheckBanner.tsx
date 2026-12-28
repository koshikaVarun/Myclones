import { useEffect, useState } from 'react';
import { BellRing } from 'lucide-react';

interface WakeUpCheckBannerProps {
  alarmLabel: string;
  mode: 'waiting' | 'active';
  secondsLeft: number;
  onConfirmAwake: () => void;
  onTriggerNow: () => void;
  onExpired: () => void;
}

export function WakeUpCheckBanner({
  alarmLabel,
  mode,
  secondsLeft,
  onConfirmAwake,
  onTriggerNow,
  onExpired,
}: WakeUpCheckBannerProps) {
  const [countdown, setCountdown] = useState(secondsLeft);

  useEffect(() => {
    setCountdown(secondsLeft);
  }, [secondsLeft, mode]);

  useEffect(() => {
    const id = window.setInterval(() => {
      setCountdown((prev) => {
        if (prev <= 1) {
          window.clearInterval(id);
          if (mode === 'active') onExpired();
          else onTriggerNow();
          return 0;
        }
        return prev - 1;
      });
    }, 1000);
    return () => window.clearInterval(id);
  }, [mode, onExpired, onTriggerNow]);

  if (mode === 'waiting') {
    const mins = Math.floor(countdown / 60);
    const secs = countdown % 60;
    return (
      <div className="mb-6 rounded-2xl border border-[#75508A]/40 bg-[#2E2534] px-5 py-3.5 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
        <div className="text-sm text-[#A9A1B0]">
          Wake-Up Check scheduled for{' '}
          <strong className="text-[#F4F2F5] font-medium">{alarmLabel}</strong> in{' '}
          <span className="tabular-nums text-[#F4F2F5] font-semibold">
            {mins}:{String(secs).padStart(2, '0')}
          </span>
        </div>
        <div className="flex items-center gap-2 shrink-0">
          <button
            type="button"
            onClick={onTriggerNow}
            className="min-h-[36px] px-3.5 rounded-lg border border-[#75508A]/60 text-xs font-medium text-[#F4F2F5] hover:bg-[#75508A]/20 transition-colors cursor-pointer"
          >
            Preview Check Now
          </button>
          <button
            type="button"
            onClick={onConfirmAwake}
            className="min-h-[36px] px-3 rounded-lg text-xs font-medium text-[#A9A1B0] hover:text-[#F4F2F5] transition-colors cursor-pointer"
          >
            Cancel
          </button>
        </div>
      </div>
    );
  }

  return (
    <div
      role="alertdialog"
      aria-label="Wake-Up Check"
      className="fixed bottom-6 left-1/2 -translate-x-1/2 z-40 w-[calc(100%-2rem)] max-w-lg rounded-2xl border border-[#75508A] bg-[#2E2534] p-5 shadow-2xl"
    >
      <div className="flex items-start gap-3.5">
        <div className="w-10 h-10 rounded-xl bg-[#1B1A1B] border border-[#E2B243]/60 text-[#E2B243] flex items-center justify-center shrink-0">
          <BellRing className="w-5 h-5" />
        </div>
        <div className="flex-1 min-w-0">
          <div className="flex items-center justify-between gap-2">
            <h3 className="text-base font-semibold text-[#F4F2F5]">Are you awake?</h3>
            <span className="tabular-nums text-sm font-bold text-[#E2B243]">{countdown}s</span>
          </div>
          <p className="text-xs text-[#A9A1B0] mt-0.5">
            Confirm within 60 seconds or <strong className="text-[#F4F2F5]">{alarmLabel}</strong> will ring again.
          </p>
          <div className="mt-3 h-1.5 w-full rounded-full bg-[#1B1A1B] overflow-hidden">
            <div
              className="h-full bg-[#E2B243] transition-[width] duration-1000 linear"
              style={{ width: `${Math.max(0, Math.min(100, (countdown / 60) * 100))}%` }}
            />
          </div>
          <button
            type="button"
            onClick={onConfirmAwake}
            className="mt-4 w-full min-h-[44px] rounded-xl bg-[#E2B243] hover:bg-[#ecc25c] text-[#1B1A1B] text-sm font-bold transition-colors cursor-pointer"
          >
            I'm Awake
          </button>
        </div>
      </div>
    </div>
  );
}
