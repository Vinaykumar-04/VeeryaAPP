"use client";

import * as React from "react";
import { AnimatePresence, motion } from "framer-motion";
import { LINKS } from "@/lib/assets";
import { buttonVariants } from "@/components/ui/button";
import { HeroPhoneScene } from "@/components/three/HeroPhoneScene";
import { cn } from "@/lib/utils";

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

function AnimatedDigit({ value }: { value: string }) {
  return (
    <div className="relative h-9 overflow-hidden sm:h-10">
      <AnimatePresence mode="popLayout" initial={false}>
        <motion.span
          key={value}
          initial={{ y: 18, opacity: 0, filter: "blur(4px)" }}
          animate={{ y: 0, opacity: 1, filter: "blur(0px)" }}
          exit={{ y: -18, opacity: 0, filter: "blur(4px)" }}
          transition={{ duration: 0.32, ease: [0.22, 1, 0.36, 1] }}
          className="block font-mono text-2xl font-semibold tracking-tight text-white tabular-nums sm:text-3xl"
        >
          {value}
        </motion.span>
      </AnimatePresence>
    </div>
  );
}

export function HeroSection() {
  const countdown = useCountdown();

  return (
    <section className="relative overflow-hidden py-16 sm:py-24">
      <div className="mx-auto grid max-w-6xl grid-cols-1 items-center gap-12 px-4 sm:px-6 lg:grid-cols-12">
        <div className="text-center lg:col-span-6 lg:text-left">
          <div className="mb-6 inline-flex items-center gap-2 rounded-full border border-white/12 bg-surface px-3.5 py-1.5 text-xs font-medium text-white/75">
            <span className="h-1.5 w-1.5 rounded-full bg-crimson-bright" aria-hidden="true" />
            <span>Indus Appstore &amp; GitHub</span>
          </div>

          <h1 className="font-serif text-4xl font-bold tracking-tight text-white sm:text-5xl lg:text-6xl lg:leading-[1.06]">
            Build your Charya. Own every day.
          </h1>

          <p className="mx-auto mt-5 max-w-lg text-base leading-relaxed text-white/70 sm:text-lg lg:mx-0">
            Habits, automatic streaks, Katch-McArdle macros, strength training,
            and daily wellness in one focused Android app.
          </p>

          {/* Animated Roll Countdown */}
          <div className="mx-auto mt-9 max-w-md lg:mx-0">
            {countdown?.launched ? (
              <div className="rounded-2xl border border-crimson/40 bg-crimson/10 px-4 py-3 text-sm font-medium text-white">
                Veerya Charya v1.0.0 is live on Indus Appstore and GitHub.
              </div>
            ) : (
              <div>
                <div
                  className="grid grid-cols-4 gap-3"
                  aria-label="Countdown to December 15, 2026 launch"
                >
                  {[
                    { label: "Days", val: countdown?.days ?? "--" },
                    { label: "Hours", val: countdown?.hours ?? "--" },
                    { label: "Mins", val: countdown?.minutes ?? "--" },
                    { label: "Secs", val: countdown?.seconds ?? "--" },
                  ].map((unit) => (
                    <div
                      key={unit.label}
                      className="rounded-2xl border border-white/12 bg-surface px-2 py-3.5 text-center"
                    >
                      <AnimatedDigit value={unit.val} />
                      <span className="mt-1 block text-[11px] font-medium uppercase tracking-wider text-white/45">
                        {unit.label}
                      </span>
                    </div>
                  ))}
                </div>
                <p className="mt-3 text-xs text-white/50">
                  Launching December 15, 2026 at 11:48 AM IST
                </p>
              </div>
            )}
          </div>

          {/* Minimal Symmetric CTAs */}
          <div className="mt-8 grid max-w-md grid-cols-1 gap-3 mx-auto sm:grid-cols-2 lg:mx-0">
            <a
              href={LINKS.indusStore}
              className={cn(buttonVariants({ variant: "primary", size: "lg" }), "w-full font-medium")}
            >
              Download on Indus Appstore
            </a>

            <a
              href={LINKS.githubRepo}
              target="_blank"
              rel="noopener noreferrer"
              className={cn(buttonVariants({ variant: "glass", size: "lg" }), "w-full font-medium")}
            >
              View on GitHub
            </a>
          </div>
        </div>

        <div className="lg:col-span-6">
          <HeroPhoneScene />
        </div>
      </div>
    </section>
  );
}
