import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Delete, Smartphone } from 'lucide-react';
import {
  DIFFICULTY_LABELS,
  MissionDifficulty,
  MissionType,
  TYPING_PHRASES,
  generateMathProblem,
} from '../types/alarm';

interface MissionRunnerProps {
  missionType: MissionType;
  difficulty: MissionDifficulty;
  targetCount: number;
  onComplete: () => void;
  sandbox?: boolean;
}

export function MissionRunner({
  missionType,
  difficulty,
  targetCount,
  onComplete,
  sandbox = false,
}: MissionRunnerProps) {
  if (missionType === 'MATH') {
    return (
      <MathMission
        difficulty={difficulty}
        targetCount={Math.max(1, targetCount)}
        onComplete={onComplete}
        sandbox={sandbox}
      />
    );
  }
  if (missionType === 'SHAKE') {
    return (
      <ShakeMission
        difficulty={difficulty}
        targetCount={Math.max(5, targetCount)}
        onComplete={onComplete}
      />
    );
  }
  if (missionType === 'TYPING') {
    return (
      <TypingMission
        difficulty={difficulty}
        targetCount={Math.max(1, targetCount)}
        onComplete={onComplete}
      />
    );
  }
  return null;
}

function MathMission({
  difficulty,
  targetCount,
  onComplete,
  sandbox,
}: {
  difficulty: MissionDifficulty;
  targetCount: number;
  onComplete: () => void;
  sandbox: boolean;
}) {
  const [solved, setSolved] = useState(0);
  const [problem, setProblem] = useState(() => generateMathProblem(difficulty));
  const [input, setInput] = useState('');
  const [wrong, setWrong] = useState(false);

  useEffect(() => {
    setSolved(0);
    setProblem(generateMathProblem(difficulty));
    setInput('');
    setWrong(false);
  }, [difficulty, targetCount]);

  const submit = useCallback(() => {
    if (input.trim() === '') return;
    if (Number(input) === problem.answer) {
      const next = solved + 1;
      if (next >= targetCount) {
        onComplete();
      } else {
        setSolved(next);
        setProblem(generateMathProblem(difficulty));
        setInput('');
      }
    } else {
      setWrong(true);
      setInput('');
      if (typeof navigator !== 'undefined' && 'vibrate' in navigator) {
        navigator.vibrate(140);
      }
      window.setTimeout(() => setWrong(false), 400);
    }
  }, [difficulty, input, onComplete, problem.answer, solved, targetCount]);

  const handleKey = (key: string) => {
    if (key === 'C') {
      setInput('');
    } else if (key === 'DEL') {
      setInput((prev) => prev.slice(0, -1));
    } else if (key === 'OK') {
      submit();
    } else if (input.length < 6) {
      setInput((prev) => prev + key);
    }
  };

  const rows = [
    ['7', '8', '9'],
    ['4', '5', '6'],
    ['1', '2', '3'],
    ['C', '0', 'OK'],
  ];

  const progressPct = Math.min(100, Math.round((solved / targetCount) * 100));

  return (
    <div className="w-full max-w-md mx-auto flex flex-col gap-5">
      <div className="text-center space-y-2">
        <div className="text-xs font-medium text-[#A9A1B0]">
          Math Mission · {DIFFICULTY_LABELS[difficulty]}
        </div>
        <div className="text-sm text-[#F4F2F5] tabular-nums">
          Solved {solved} of {targetCount}
        </div>
        <div className="h-1.5 w-full rounded-full bg-[#2E2534] overflow-hidden">
          <div
            className="h-full bg-[#E2B243] transition-[width] duration-300"
            style={{ width: `${progressPct}%` }}
          />
        </div>
      </div>

      <div
        className={`rounded-2xl border p-6 text-center transition-colors ${
          wrong
            ? 'border-[#C95E6D] bg-[#C95E6D]/15 animate-wake-shake'
            : 'border-[#75508A]/45 bg-[#2E2534]'
        }`}
      >
        <div className="font-display text-5xl sm:text-6xl font-bold text-[#F4F2F5] tabular-nums tracking-tight">
          {problem.expression}
        </div>
        <div
          className={`mt-5 rounded-xl border py-3.5 px-4 flex items-center justify-between ${
            wrong ? 'border-[#C95E6D]/60 bg-[#1B1A1B]' : 'border-[#75508A]/35 bg-[#1B1A1B]'
          }`}
        >
          <span
            className={`font-display text-4xl font-bold tabular-nums mx-auto ${
              wrong ? 'text-[#E38593]' : input ? 'text-[#F4F2F5]' : 'text-[#6D6475]'
            }`}
          >
            {input || '?'}
          </span>
          {input && (
            <button
              type="button"
              onClick={() => handleKey('DEL')}
              aria-label="Backspace"
              className="text-[#A9A1B0] hover:text-[#F4F2F5] p-1 cursor-pointer"
            >
              <Delete className="w-5 h-5" />
            </button>
          )}
        </div>
        {wrong && (
          <p className="mt-2.5 text-xs font-medium text-[#E38593]">
            Incorrect answer — try again
          </p>
        )}
      </div>

      <div className="grid grid-cols-3 gap-2.5">
        {rows.flat().map((key) => {
          const isSubmit = key === 'OK';
          return (
            <button
              key={key}
              type="button"
              onClick={() => handleKey(key)}
              className={`min-h-[58px] rounded-xl font-display text-2xl font-bold transition-all active:scale-95 cursor-pointer ${
                isSubmit
                  ? 'bg-[#E2B243] hover:bg-[#ecc25c] text-[#1B1A1B]'
                  : 'bg-[#262526] hover:bg-[#2E2534] text-[#F4F2F5] border border-[#75508A]/30'
              }`}
            >
              {key === 'OK' ? (sandbox ? 'Check' : 'OK') : key}
            </button>
          );
        })}
      </div>
    </div>
  );
}

function ShakeMission({
  difficulty,
  targetCount,
  onComplete,
}: {
  difficulty: MissionDifficulty;
  targetCount: number;
  onComplete: () => void;
}) {
  const [remaining, setRemaining] = useState(targetCount);
  const [pulse, setPulse] = useState(false);
  const [sensorState, setSensorState] = useState<'idle' | 'active' | 'denied'>('idle');
  const lastShakeRef = useRef(0);

  const threshold = difficulty === 'EASY' ? 13.5 : difficulty === 'MEDIUM' ? 17.5 : 21.5;
  const intensityLabel =
    difficulty === 'EASY' ? 'Light shake' : difficulty === 'MEDIUM' ? 'Firm shake' : 'Vigorous shake';

  useEffect(() => {
    setRemaining(targetCount);
  }, [difficulty, targetCount]);

  const registerShake = useCallback(() => {
    const now = Date.now();
    if (now - lastShakeRef.current < 180) return;
    lastShakeRef.current = now;
    setPulse(true);
    window.setTimeout(() => setPulse(false), 180);
    setRemaining((prev) => {
      const next = Math.max(0, prev - 1);
      if (next === 0) {
        window.setTimeout(() => onComplete(), 120);
      }
      return next;
    });
  }, [onComplete]);

  useEffect(() => {
    const onMotion = (event: DeviceMotionEvent) => {
      const acc = event.accelerationIncludingGravity;
      if (!acc) return;
      const mag = Math.sqrt((acc.x ?? 0) ** 2 + (acc.y ?? 0) ** 2 + (acc.z ?? 0) ** 2);
      if (mag > threshold) registerShake();
    };
    window.addEventListener('devicemotion', onMotion);
    return () => window.removeEventListener('devicemotion', onMotion);
  }, [registerShake, threshold]);

  useEffect(() => {
    const onKeyDown = (e: KeyboardEvent) => {
      if (e.code === 'Space' && document.activeElement?.tagName !== 'BUTTON') {
        e.preventDefault();
        registerShake();
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [registerShake]);

  const enableMotionPermission = async () => {
    const dm = DeviceMotionEvent as unknown as { requestPermission?: () => Promise<string> };
    if (typeof dm?.requestPermission === 'function') {
      try {
        const res = await dm.requestPermission();
        setSensorState(res === 'granted' ? 'active' : 'denied');
      } catch {
        setSensorState('denied');
      }
    } else {
      setSensorState('active');
    }
  };

  const progress = Math.min(1, Math.max(0, (targetCount - remaining) / targetCount));
  const radius = 88;
  const circumference = 2 * Math.PI * radius;
  const dashOffset = circumference * (1 - progress);

  return (
    <div className="w-full max-w-md mx-auto flex flex-col items-center gap-6 text-center">
      <div>
        <div className="text-xs font-medium text-[#A9A1B0]">
          Shake Mission · {DIFFICULTY_LABELS[difficulty]}
        </div>
        <div className="text-sm text-[#F4F2F5] mt-1">
          {intensityLabel} · Shake your phone or tap below
        </div>
      </div>

      <div
        className={`relative w-52 h-52 flex items-center justify-center transition-transform duration-150 ${
          pulse ? 'scale-105' : 'scale-100'
        }`}
      >
        <svg className="w-full h-full -rotate-90" viewBox="0 0 200 200">
          <circle
            cx="100"
            cy="100"
            r={radius}
            fill="none"
            stroke="#2E2534"
            strokeWidth="12"
          />
          <circle
            cx="100"
            cy="100"
            r={radius}
            fill="none"
            stroke="#E2B243"
            strokeWidth="12"
            strokeLinecap="round"
            strokeDasharray={circumference}
            strokeDashoffset={dashOffset}
            className="transition-[stroke-dashoffset] duration-150"
          />
        </svg>
        <div className="absolute inset-0 flex flex-col items-center justify-center">
          <span className="font-display text-7xl font-bold tabular-nums text-[#F4F2F5] leading-none">
            {remaining}
          </span>
          <span className="text-xs text-[#A9A1B0] mt-1">shakes left</span>
        </div>
      </div>

      <div className="w-full space-y-2.5">
        <button
          type="button"
          onClick={registerShake}
          className="w-full min-h-[54px] rounded-xl bg-[#E2B243] hover:bg-[#ecc25c] text-[#1B1A1B] font-bold text-base flex items-center justify-center gap-2 transition-all active:scale-95 cursor-pointer"
        >
          <Smartphone className="w-5 h-5" />
          Shake Now (or press Space)
        </button>

        {sensorState === 'idle' && (
          <button
            type="button"
            onClick={enableMotionPermission}
            className="w-full min-h-[42px] rounded-xl border border-[#75508A]/40 text-xs font-medium text-[#A9A1B0] hover:text-[#F4F2F5] hover:bg-[#2E2534]/50 transition-colors cursor-pointer"
          >
            Enable Phone Motion Sensor
          </button>
        )}
        {sensorState === 'active' && (
          <p className="text-xs text-[#A9A1B0]">Motion sensor ready</p>
        )}
        {sensorState === 'denied' && (
          <p className="text-xs text-[#A9A1B0]">Motion access declined — use the button above</p>
        )}
      </div>
    </div>
  );
}

function TypingMission({
  difficulty,
  targetCount,
  onComplete,
}: {
  difficulty: MissionDifficulty;
  targetCount: number;
  onComplete: () => void;
}) {
  const pool = useMemo(() => {
    const list = [...TYPING_PHRASES[difficulty]];
    return list.sort(() => Math.random() - 0.5);
  }, [difficulty]);

  const [completed, setCompleted] = useState(0);
  const [input, setInput] = useState('');
  const [pasteWarning, setPasteWarning] = useState(false);

  useEffect(() => {
    setCompleted(0);
    setInput('');
  }, [difficulty, targetCount]);

  const phrase = pool[completed % pool.length];
  const isMatch = input === phrase;
  const progressPct = Math.min(100, Math.round((completed / targetCount) * 100));

  const blockPaste = (e: React.ClipboardEvent) => {
    e.preventDefault();
    setPasteWarning(true);
    window.setTimeout(() => setPasteWarning(false), 1800);
  };

  const handleChange = (next: string) => {
    if (next.length - input.length > 4) {
      setPasteWarning(true);
      window.setTimeout(() => setPasteWarning(false), 1800);
      return;
    }
    setInput(next);
  };

  const advance = () => {
    if (!isMatch) return;
    const next = completed + 1;
    if (next >= targetCount) {
      onComplete();
    } else {
      setCompleted(next);
      setInput('');
    }
  };

  return (
    <div className="w-full max-w-lg mx-auto flex flex-col gap-5">
      <div className="text-center space-y-2">
        <div className="text-xs font-medium text-[#A9A1B0]">
          Typing Mission · {DIFFICULTY_LABELS[difficulty]}
        </div>
        <div className="text-sm text-[#F4F2F5] tabular-nums">
          Phrase {completed + 1} of {targetCount} · Copy and paste disabled
        </div>
        <div className="h-1.5 w-full rounded-full bg-[#2E2534] overflow-hidden">
          <div
            className="h-full bg-[#E2B243] transition-[width] duration-300"
            style={{ width: `${progressPct}%` }}
          />
        </div>
      </div>

      <div
        onCopy={(e) => e.preventDefault()}
        className="rounded-2xl border border-[#75508A]/45 bg-[#2E2534] p-5 text-lg font-medium text-[#F4F2F5] leading-relaxed select-none"
      >
        {phrase}
      </div>

      <div>
        <textarea
          rows={3}
          value={input}
          onChange={(e) => handleChange(e.target.value)}
          onPaste={blockPaste}
          onDrop={(e) => e.preventDefault()}
          onContextMenu={(e) => e.preventDefault()}
          placeholder="Type the exact phrase above..."
          className={`w-full rounded-xl border bg-[#1B1A1B] p-4 text-sm text-[#F4F2F5] placeholder:text-[#766e7d] focus:outline-none transition-colors ${
            isMatch
              ? 'border-[#E2B243]'
              : 'border-[#75508A]/35 focus:border-[#75508A]'
          }`}
        />
        <div className="mt-1.5 flex items-center justify-between text-xs">
          <span className={pasteWarning ? 'text-[#E38593]' : 'text-[#A9A1B0]'}>
            {pasteWarning
              ? 'Paste blocked — type manually'
              : `${input.length} / ${phrase.length} characters`}
          </span>
          {isMatch && <span className="text-[#E2B243] font-medium">Exact match</span>}
        </div>
      </div>

      <button
        type="button"
        disabled={!isMatch}
        onClick={advance}
        className="w-full min-h-[52px] rounded-xl bg-[#E2B243] hover:bg-[#ecc25c] disabled:bg-[#2E2534] disabled:text-[#766e7d] text-[#1B1A1B] font-bold text-sm transition-colors cursor-pointer disabled:cursor-not-allowed"
      >
        {completed + 1 >= targetCount ? 'Complete Mission' : 'Next Phrase'}
      </button>
    </div>
  );
}
