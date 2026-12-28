import { useState } from 'react';
import { CheckCircle2, AlertCircle, Volume2, Bell, Smartphone, BatteryCharging } from 'lucide-react';
import { alarmAudioEngine } from '../audio/alarmAudioEngine';

export function PermissionsPanel() {
  const [notifPermission, setNotifPermission] = useState<string>(() =>
    typeof Notification === 'undefined' ? 'unsupported' : Notification.permission
  );
  const [audioUnlocked, setAudioUnlocked] = useState(false);

  const supportsVibration = typeof navigator !== 'undefined' && 'vibrate' in navigator;
  const supportsMotion = typeof window !== 'undefined' && 'DeviceMotionEvent' in window;

  const requestNotifications = async () => {
    if (typeof Notification === 'undefined') return;
    const res = await Notification.requestPermission();
    setNotifPermission(res);
  };

  const unlockAudio = () => {
    alarmAudioEngine.unlock();
    alarmAudioEngine.preview('DEFAULT_ALARM', 65);
    setAudioUnlocked(true);
  };

  const deviceReadiness = [
    {
      title: 'Exact Alarm Timing',
      subtitle: 'Punctual ringing',
      detail: 'Wakes you on the exact minute even when your phone has been idle overnight.',
    },
    {
      title: 'Alert Notifications',
      subtitle: 'Follow-up reminders',
      detail: 'Displays active alarm controls and optional 60-second Wake-Up Check prompts.',
    },
    {
      title: 'Lock-Screen Wake',
      subtitle: 'Full-screen display',
      detail: 'Lights up your screen and opens your wake-up mission directly over the lock screen.',
    },
    {
      title: 'Unrestricted Background Power',
      subtitle: 'Battery protection',
      detail: 'Keeps Wakey exempt from power-saving pauses so morning alarms are never delayed.',
    },
  ];

  return (
    <div className="space-y-8">
      <div>
        <h2 className="text-2xl font-semibold text-[#F4F2F5]">Reliability</h2>
        <p className="text-sm text-[#A9A1B0] mt-1 max-w-2xl">
          Check sound, notifications, motion, and vibration readiness so your alarms wake you reliably every morning.
        </p>
      </div>

      {/* Live Device Checks */}
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
        <StatusCard
          icon={<Volume2 className="w-4 h-4" />}
          title="Alarm Sound"
          ok={audioUnlocked}
          statusText={audioUnlocked ? 'Ready' : 'Check audio'}
          detail="Plays looping wake-up tones with optional gradual volume ramp."
          actionLabel={audioUnlocked ? 'Play Test Beep' : 'Test Sound'}
          onAction={unlockAudio}
        />
        <StatusCard
          icon={<Bell className="w-4 h-4" />}
          title="Notifications"
          ok={notifPermission === 'granted'}
          statusText={
            notifPermission === 'granted'
              ? 'Enabled'
              : notifPermission === 'unsupported'
              ? 'Unavailable'
              : 'Needed'
          }
          detail="Required for optional Wake-Up Check follow-up alerts."
          actionLabel={notifPermission === 'granted' ? undefined : 'Allow Alerts'}
          onAction={
            notifPermission === 'granted' || notifPermission === 'unsupported'
              ? undefined
              : requestNotifications
          }
        />
        <StatusCard
          icon={<Smartphone className="w-4 h-4" />}
          title="Motion Sensor"
          ok={supportsMotion}
          statusText={supportsMotion ? 'Available' : 'Tap fallback'}
          detail="Powers the Shake mission using your device movement."
        />
        <StatusCard
          icon={<BatteryCharging className="w-4 h-4" />}
          title="Vibration"
          ok={supportsVibration}
          statusText={supportsVibration ? 'Supported' : 'Unavailable'}
          detail="Adds repeating haptic pulses while your alarm is ringing."
          actionLabel={supportsVibration ? 'Test Vibration' : undefined}
          onAction={supportsVibration ? () => navigator.vibrate(250) : undefined}
        />
      </div>

      {/* Consumer Reliability Essentials */}
      <div className="rounded-2xl border border-[#75508A]/35 bg-[#262526] overflow-hidden">
        <div className="px-6 py-4 border-b border-[#75508A]/25 bg-[#2E2534]/45">
          <h3 className="text-base font-semibold text-[#F4F2F5]">
            Morning Alarm Essentials
          </h3>
          <p className="text-xs text-[#A9A1B0] mt-0.5">
            Four safeguards built into Wakey to keep your wake-up routine dependable.
          </p>
        </div>
        <div className="divide-y divide-[#75508A]/20">
          {deviceReadiness.map((item) => (
            <div
              key={item.title}
              className="px-6 py-4 flex flex-col sm:flex-row sm:items-center sm:justify-between gap-2"
            >
              <div className="space-y-0.5">
                <div className="text-sm font-semibold text-[#F4F2F5]">{item.title}</div>
                <p className="text-xs text-[#A9A1B0]">{item.detail}</p>
              </div>
              <span className="text-xs font-medium text-[#A9A1B0] whitespace-nowrap shrink-0">
                {item.subtitle}
              </span>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}

function StatusCard({
  icon,
  title,
  ok,
  statusText,
  detail,
  actionLabel,
  onAction,
}: {
  icon: React.ReactNode;
  title: string;
  ok: boolean;
  statusText: string;
  detail: string;
  actionLabel?: string;
  onAction?: () => void;
}) {
  return (
    <div
      className={`rounded-2xl border p-5 flex flex-col justify-between gap-4 transition-colors ${
        ok
          ? 'border-[#75508A]/50 bg-[#2E2534]/75'
          : 'border-[#75508A]/25 bg-[#262526]'
      }`}
    >
      <div>
        <div className="flex items-center justify-between gap-2">
          <span className="text-[#75508A]">{icon}</span>
          <span
            className={`flex items-center gap-1 text-xs font-medium ${
              ok ? 'text-[#F4F2F5]' : 'text-[#A9A1B0]'
            }`}
          >
            {ok ? (
              <CheckCircle2 className="w-3.5 h-3.5 text-[#E2B243]" />
            ) : (
              <AlertCircle className="w-3.5 h-3.5 text-[#75508A]" />
            )}
            {statusText}
          </span>
        </div>
        <h3 className="text-sm font-semibold text-[#F4F2F5] mt-3">{title}</h3>
        <p className="text-xs text-[#A9A1B0] mt-1 leading-relaxed">{detail}</p>
      </div>
      {actionLabel && onAction && (
        <button
          type="button"
          onClick={onAction}
          className="w-full min-h-[38px] rounded-xl border border-[#75508A]/45 bg-[#1B1A1B]/60 text-xs font-medium text-[#F4F2F5] hover:bg-[#2E2534] hover:border-[#75508A] transition-colors cursor-pointer"
        >
          {actionLabel}
        </button>
      )}
    </div>
  );
}
