"use client";

import * as React from "react";
import { AnimatePresence, motion, useReducedMotion } from "framer-motion";
import { Download, ArrowUpRight, Clock } from "lucide-react";
import { LINKS, withBasePath } from "@/lib/assets";

const TARGET_ISO = "2026-12-15T11:48:00+05:30";
const TARGET_MS = new Date(TARGET_ISO).getTime();

type CountdownState = {
  hours: string;
  minutes: string;
  seconds: string;
  launched: boolean;
};

type BurstParticle = {
  id: number;
  x: number;
  y: number;
  size: number;
  colorClass: string;
  delay: number;
  duration: number;
};

// Deterministic crimson-and-amber burst geometry to avoid SSR/render randomness.
const BURST_PARTICLES: BurstParticle[] = Array.from({ length: 24 }, (_, i) => {
  const angle = (i / 24) * Math.PI * 2 + (i % 2 === 0 ? 0.08 : -0.06);
  const radius = 84 + ((i * 37) % 108);
  const colors = [
    "bg-crimson-bright shadow-[0_0_12px_rgba(255,30,56,0.9)]",
    "bg-amber-400 shadow-[0_0_12px_rgba(251,191,36,0.9)]",
    "bg-crimson shadow-[0_0_10px_rgba(239,35,60,0.85)]",
    "bg-amber-500 shadow-[0_0_10px_rgba(245,158,11,0.85)]",
  ];
  return {
    id: i,
    x: Math.round(Math.cos(angle) * radius),
    y: Math.round(Math.sin(angle) * radius * 0.72),
    size: i % 3 === 0 ? 8 : i % 2 === 0 ? 6 : 4,
    colorClass: colors[i % colors.length],
    delay: (i % 4) * 0.025,
    duration: 0.62 + (i % 5) * 0.06,
  };
});

function useCountdown(): CountdownState | null {
  const [remaining, setRemaining] = React.useState<CountdownState | null>(null);

  React.useEffect(() => {
    const pad = (n: number) => String(n).padStart(2, "0");

    const compute = (): CountdownState => {
      const diff = TARGET_MS - Date.now();
      if (diff <= 0) {
        return {
          hours: "00",
          minutes: "00",
          seconds: "00",
          launched: true,
        };
      }
      const totalSeconds = Math.floor(diff / 1000);
      return {
        hours: pad(Math.floor(totalSeconds / 3600)),
        minutes: pad(Math.floor((totalSeconds % 3600) / 60)),
        seconds: pad(totalSeconds % 60),
        launched: false,
      };
    };

    const initial = compute();
    setRemaining(initial);
    if (initial.launched) return;

    const id = window.setInterval(() => {
      const next = compute();
      setRemaining(next);
      if (next.launched) {
        window.clearInterval(id);
      }
    }, 1000);

    return () => window.clearInterval(id);
  }, []);

  return remaining;
}

function CountdownUnit({
  value,
  label,
  reducedMotion,
}: {
  value: string;
  label: string;
  reducedMotion: boolean;
}) {
  return (
    <div className="flex flex-col items-center rounded-xl border border-crimson/35 bg-surface px-3 py-3 shadow-[inset_0_1px_0_rgba(255,255,255,0.06)] sm:px-5 sm:py-3.5">
      <div className="relative h-9 min-w-[3.25rem] overflow-hidden px-1 sm:h-11 sm:min-w-[4rem]">
        {reducedMotion ? (
          <span className="block font-mono text-3xl font-bold leading-9 tabular-nums text-white sm:text-4xl sm:leading-[2.75rem]">
            {value}
          </span>
        ) : (
          <AnimatePresence mode="popLayout" initial={false}>
            <motion.span
              key={value}
              initial={{ y: 12, opacity: 0 }}
              animate={{ y: 0, opacity: 1 }}
              exit={{ y: -12, opacity: 0 }}
              transition={{ duration: 0.22, ease: [0.22, 1, 0.36, 1] }}
              className="block font-mono text-3xl font-bold leading-9 tabular-nums text-white sm:text-4xl sm:leading-[2.75rem]"
            >
              {value}
            </motion.span>
          </AnimatePresence>
        )}
      </div>
      <span className="mt-1 text-[10px] font-semibold uppercase tracking-[0.2em] text-crimson-bright">
        {label}
      </span>
    </div>
  );
}

function ExplosionBurst() {
  return (
    <div
      aria-hidden="true"
      className="pointer-events-none absolute inset-0 z-20 flex items-center justify-center overflow-visible"
    >
      {/* Core radial crimson-amber flash */}
      <motion.span
        initial={{ scale: 0.35, opacity: 0.95 }}
        animate={{ scale: 2.2, opacity: 0 }}
        transition={{ duration: 0.65, ease: [0.16, 1, 0.3, 1] }}
        className="absolute h-28 w-28 rounded-full bg-[radial-gradient(circle,rgba(251,191,36,0.55)_0%,rgba(255,30,56,0.4)_48%,transparent_72%)] blur-md"
      />

      {/* Primary crimson shockwave */}
      <motion.span
        initial={{ scale: 0.4, opacity: 0.9 }}
        animate={{ scale: 2.4, opacity: 0 }}
        transition={{ duration: 0.68, ease: [0.16, 1, 0.3, 1] }}
        className="absolute h-24 w-24 rounded-full border-2 border-crimson-bright shadow-[0_0_24px_rgba(255,30,56,0.75)]"
      />

      {/* Secondary amber shockwave */}
      <motion.span
        initial={{ scale: 0.3, opacity: 0.85 }}
        animate={{ scale: 2.7, opacity: 0 }}
        transition={{ duration: 0.8, delay: 0.05, ease: [0.16, 1, 0.3, 1] }}
        className="absolute h-24 w-24 rounded-full border border-amber-400/90"
      />

      {/* Crimson and amber sparks */}
      {BURST_PARTICLES.map((p) => (
        <motion.span
          key={p.id}
          initial={{ x: 0, y: 0, scale: 1, opacity: 1 }}
          animate={{ x: p.x, y: p.y, scale: 0.15, opacity: 0 }}
          transition={{
            duration: p.duration,
            delay: p.delay,
            ease: [0.16, 1, 0.3, 1],
          }}
          style={{ width: p.size, height: p.size }}
          className={`absolute rounded-full ${p.colorClass}`}
        />
      ))}
    </div>
  );
}

export function HeroSection() {
  const countdown = useCountdown();
  const prefersReducedMotion = useReducedMotion() === true;
  const launched = countdown?.launched === true;

  return (
    <section className="relative flex min-h-[calc(100svh-5rem)] flex-col items-center justify-center overflow-hidden bg-black px-4 py-12 text-center sm:px-8 sm:py-16">
      <div className="mx-auto flex w-full max-w-3xl flex-col items-center">
        {/* Uploaded Brand Logo Centerpiece */}
        <motion.img
          src={withBasePath("/assets/logo.png")}
          alt="Veerya Charya emblem"
          initial={prefersReducedMotion ? false : { scale: 0.94, opacity: 0.9 }}
          animate={{ scale: 1, opacity: 1 }}
          transition={
            prefersReducedMotion
              ? { duration: 0 }
              : { duration: 0.5, ease: [0.16, 1, 0.3, 1] }
          }
          className="mb-5 h-24 w-24 object-contain sm:mb-6 sm:h-32 sm:w-32 lg:h-40 lg:w-40"
        />

        <p className="mb-3 text-[10px] font-semibold uppercase tracking-[0.2em] text-crimson-bright sm:mb-4 sm:text-[11px] sm:tracking-[0.22em]">
          DIRECT ANDROID APK (v1.0.0) &middot; INDUS APPSTORE IN REVIEW
        </p>

        <h1 className="font-display text-[clamp(2.5rem,9vw,4.75rem)] uppercase leading-[0.94] tracking-tight text-white">
          BUILD YOUR CHARYA.
          <br />
          <span className="text-crimson-bright">OWN EVERY DAY.</span>
        </h1>

        <p className="mt-5 max-w-xl text-sm leading-relaxed text-white/75 sm:text-base">
          Habits, automatic streaks, Katch-McArdle macros, strength training,
          and daily wellness in one focused Android app.
        </p>

        {/* Interactive Launch Countdown -> Explosion Reveal */}
        <div className="relative mt-9 w-full max-w-md overflow-visible">
          {launched && !prefersReducedMotion ? <ExplosionBurst /> : null}

          <AnimatePresence mode="wait" initial={false}>
            {launched ? (
              <motion.div
                key="launch-cta"
                initial={
                  prefersReducedMotion
                    ? { opacity: 0 }
                    : { opacity: 0, scale: 0.86, y: 8 }
                }
                animate={{ opacity: 1, scale: 1, y: 0 }}
                transition={
                  prefersReducedMotion
                    ? { duration: 0.15 }
                    : {
                        delay: 0.14,
                        duration: 0.45,
                        ease: [0.16, 1, 0.3, 1],
                      }
                }
                className="relative z-10 flex flex-col items-center"
              >
                <a
                  href={LINKS.directApk}
                  download="VeeryaAPP.apk"
                  className="inline-flex h-12 w-full max-w-xs items-center justify-center gap-2.5 rounded-full border border-crimson-bright bg-crimson px-7 text-xs font-semibold uppercase tracking-wider text-white shadow-[0_0_28px_rgba(239,35,60,0.45)] transition-all hover:bg-crimson-bright hover:shadow-[0_0_34px_rgba(255,30,56,0.65)] active:scale-[0.98]"
                >
                  <Download className="h-4 w-4" aria-hidden="true" />
                  <span>Download APK (v1.0.0)</span>
                </a>

                <p className="mt-3 text-xs font-medium tracking-wide text-white/70">
                  Direct Android APK &bull; v1.0.0 &bull; Free Download
                </p>

                <div className="mt-3.5 flex flex-wrap items-center justify-center gap-2.5">
                  <span className="inline-flex items-center gap-1.5 rounded-full border border-white/15 bg-surface px-3 py-1 text-[11px] font-medium uppercase tracking-wider text-white/65">
                    <Clock className="h-3 w-3 text-amber-400" aria-hidden="true" />
                    Indus Appstore (In Review)
                  </span>
                  <a
                    href={LINKS.githubReleases}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="inline-flex items-center gap-1 rounded-full border border-white/15 bg-black px-3 py-1 text-[11px] font-semibold uppercase tracking-wider text-white/80 transition-colors hover:border-crimson-bright hover:text-crimson-bright"
                  >
                    <span>Release v1.0.0</span>
                    <ArrowUpRight className="h-3 w-3" aria-hidden="true" />
                  </a>
                </div>
              </motion.div>
            ) : (
              <motion.div
                key="countdown-timer"
                initial={false}
                exit={
                  prefersReducedMotion
                    ? { opacity: 0, transition: { duration: 0.12 } }
                    : {
                        opacity: 0,
                        scale: 1.14,
                        filter: "blur(6px)",
                        transition: { duration: 0.24, ease: [0.4, 0, 1, 1] },
                      }
                }
                className="relative z-10 flex flex-col items-center"
              >
                <div
                  className="inline-flex items-center gap-2 sm:gap-3"
                  aria-label="Countdown to December 15, 2026 at 11:48 AM IST"
                >
                  <CountdownUnit
                    value={countdown?.hours ?? "--"}
                    label="Hrs"
                    reducedMotion={prefersReducedMotion}
                  />
                  <span
                    aria-hidden="true"
                    className="pb-4 font-mono text-2xl font-bold text-crimson-bright sm:text-3xl"
                  >
                    :
                  </span>
                  <CountdownUnit
                    value={countdown?.minutes ?? "--"}
                    label="Min"
                    reducedMotion={prefersReducedMotion}
                  />
                  <span
                    aria-hidden="true"
                    className="pb-4 font-mono text-2xl font-bold text-crimson-bright sm:text-3xl"
                  >
                    :
                  </span>
                  <CountdownUnit
                    value={countdown?.seconds ?? "--"}
                    label="Sec"
                    reducedMotion={prefersReducedMotion}
                  />
                </div>

                <p className="mt-3.5 text-[11px] font-medium uppercase tracking-widest text-white/60">
                  Launching Dec 15 &bull; 11:48 AM IST
                </p>

                <div className="mt-5 flex flex-wrap items-center justify-center gap-3">
                  <a
                    href={LINKS.githubReleases}
                    target="_blank"
                    rel="noopener noreferrer"
                    className="inline-flex h-10 items-center justify-center gap-1.5 rounded-full border border-white/20 bg-black px-5 text-xs font-semibold uppercase tracking-wider text-white/85 transition-colors hover:border-crimson-bright hover:text-crimson-bright"
                  >
                    <span>GitHub Releases</span>
                    <ArrowUpRight className="h-3.5 w-3.5" aria-hidden="true" />
                  </a>
                  <span className="inline-flex h-10 items-center rounded-full border border-white/10 bg-surface px-4 text-[11px] font-medium uppercase tracking-wider text-white/55">
                    Indus Appstore (In Review)
                  </span>
                </div>
              </motion.div>
            )}
          </AnimatePresence>
        </div>
      </div>
    </section>
  );
}
