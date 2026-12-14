"use client";

import * as React from "react";
import { AnimatePresence, motion } from "framer-motion";
import { LINKS, withBasePath } from "@/lib/assets";

const TARGET_MS = new Date("2026-12-15T11:48:00+05:30").getTime();

function useCountdown() {
  const [remaining, setRemaining] = React.useState<{
    days: string;
    hours: string;
    minutes: string;
    seconds: string;
    launched: boolean;
  } | null>(null);

  React.useEffect(() => {
    const pad = (n: number) => String(n).padStart(2, "0");
    const tick = () => {
      const diff = TARGET_MS - Date.now();
      if (diff <= 0) {
        setRemaining({
          days: "00",
          hours: "00",
          minutes: "00",
          seconds: "00",
          launched: true,
        });
        return false;
      }
      const totalSeconds = Math.floor(diff / 1000);
      setRemaining({
        days: pad(Math.floor(totalSeconds / 86400)),
        hours: pad(Math.floor((totalSeconds % 86400) / 3600)),
        minutes: pad(Math.floor((totalSeconds % 3600) / 60)),
        seconds: pad(totalSeconds % 60),
        launched: false,
      });
      return true;
    };

    if (tick()) {
      const id = setInterval(() => {
        if (!tick()) clearInterval(id);
      }, 1000);
      return () => clearInterval(id);
    }
  }, []);

  return remaining;
}

function RollDigit({ value, label }: { value: string; label: string }) {
  return (
    <div className="rounded-xl border border-white/15 bg-black px-2 py-3 text-center">
      <div className="relative h-8 overflow-hidden sm:h-9">
        <AnimatePresence mode="popLayout" initial={false}>
          <motion.span
            key={value}
            initial={{ y: 14, opacity: 0 }}
            animate={{ y: 0, opacity: 1 }}
            exit={{ y: -14, opacity: 0 }}
            transition={{ duration: 0.25, ease: [0.22, 1, 0.36, 1] }}
            className="block font-mono text-2xl font-bold tabular-nums text-white sm:text-3xl"
          >
            {value}
          </motion.span>
        </AnimatePresence>
      </div>
      <span className="mt-1 block text-[10px] font-semibold uppercase tracking-widest text-crimson-bright">
        {label}
      </span>
    </div>
  );
}

export function HeroSection() {
  const countdown = useCountdown();

  return (
    <section className="relative flex min-h-[calc(100svh-5rem)] flex-col items-center justify-center overflow-hidden bg-black px-4 py-12 text-center sm:px-8 sm:py-16">
      <div className="mx-auto flex w-full max-w-3xl flex-col items-center">
        {/* Uploaded Brand Logo Centerpiece */}
        <motion.img
          src={withBasePath("/assets/logo.png")}
          alt="Veerya Charya emblem"
          initial={{ scale: 0.94, opacity: 0.9 }}
          animate={{ scale: 1, opacity: 1 }}
          transition={{ duration: 0.5, ease: [0.16, 1, 0.3, 1] }}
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

        {/* Live Animated Countdown */}
        <div className="mt-9 w-full max-w-md">
          {countdown?.launched ? (
            <div className="rounded-xl border border-crimson-bright/40 bg-black px-4 py-3 text-sm font-semibold uppercase tracking-wider text-crimson-bright">
              Veerya Charya v1.0.0 is Live Now
            </div>
          ) : (
            <div>
              <div
                className="grid grid-cols-4 gap-3"
                aria-label="Countdown to December 15, 2026 launch"
              >
                <RollDigit value={countdown?.days ?? "--"} label="Days" />
                <RollDigit value={countdown?.hours ?? "--"} label="Hours" />
                <RollDigit value={countdown?.minutes ?? "--"} label="Mins" />
                <RollDigit value={countdown?.seconds ?? "--"} label="Secs" />
              </div>
              <p className="mt-3 text-[11px] font-medium uppercase tracking-widest text-white/50">
                Launching December 15, 2026 &middot; 11:48 AM IST
              </p>
            </div>
          )}
        </div>

        {/* Minimal Symmetric CTAs */}
        <div className="mt-8 grid w-full max-w-md grid-cols-1 gap-3 sm:grid-cols-2">
          <a
            href={LINKS.directApk}
            download
            className="inline-flex h-11 items-center justify-center rounded-full border border-crimson-bright bg-crimson px-5 text-xs font-semibold uppercase tracking-wider text-white transition-colors hover:bg-crimson-bright"
          >
            Download APK (v1.0.0)
          </a>
          <a
            href={LINKS.githubReleases}
            target="_blank"
            rel="noopener noreferrer"
            className="inline-flex h-11 items-center justify-center rounded-full border border-white/25 bg-black px-5 text-xs font-semibold uppercase tracking-wider text-white transition-colors hover:border-crimson-bright hover:text-crimson-bright"
          >
            GitHub Releases
          </a>
        </div>
      </div>
    </section>
  );
}
