"use client";

import * as React from "react";
import { motion } from "framer-motion";
import { CalendarPlus, Download, Github, Smartphone } from "lucide-react";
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

function downloadLaunchCalendar() {
  const ics = [
    "BEGIN:VCALENDAR",
    "VERSION:2.0",
    "PRODID:-//Veerya Charya//Launch//EN",
    "BEGIN:VEVENT",
    "UID:veeryacharya-launch-2026@vinaykumar-04.github.io",
    "DTSTAMP:20261209T140000Z",
    "DTSTART:20261215T061800Z",
    "DTEND:20261215T064800Z",
    "SUMMARY:Veerya Charya v1.0.0 Launch (Indus Appstore)",
    "DESCRIPTION:Veerya Charya launches on Indus Appstore and GitHub Releases.",
    "URL:https://vinaykumar-04.github.io/VeeryaAPP/",
    "END:VEVENT",
    "END:VCALENDAR",
  ].join("\r\n");

  const blob = new Blob([ics], { type: "text/calendar;charset=utf-8" });
  const url = URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.href = url;
  a.download = "Veerya-Charya-Launch.ics";
  document.body.appendChild(a);
  a.click();
  document.body.removeChild(a);
  URL.revokeObjectURL(url);
}

export function HeroSection() {
  const countdown = useCountdown();

  return (
    <section className="relative overflow-hidden py-14 sm:py-20 lg:py-24">
      <div className="mx-auto grid max-w-6xl grid-cols-1 items-center gap-12 px-4 sm:px-6 lg:grid-cols-12">
        <motion.div
          initial={{ opacity: 1, y: 12 }}
          animate={{ opacity: 1, y: 0 }}
          transition={{ duration: 0.5, ease: [0.16, 1, 0.3, 1] }}
          className="lg:col-span-7"
        >
          <div className="mb-6 inline-flex items-center gap-2 rounded-full border border-white/15 bg-surface px-3.5 py-1.5 text-xs font-medium text-white/80">
            <Smartphone className="h-3.5 w-3.5 text-crimson-bright" aria-hidden="true" />
            <span>Available exclusively on Indus Appstore &amp; GitHub</span>
          </div>

          <h1 className="font-serif text-4xl font-bold tracking-tight text-white sm:text-5xl lg:text-6xl lg:leading-[1.06]">
            Discipline, tracked in pure OLED clarity.
          </h1>

          <p className="mt-5 max-w-xl text-base leading-relaxed text-white/75 sm:text-lg">
            Veerya Charya brings daily rituals, automatic streaks, Katch-McArdle
            macro tracking, strength workouts, and wellness check-ins into one
            fast, local-first Android companion.
          </p>

          {/* Live Launch Countdown */}
          <div className="mt-8 max-w-md">
            {countdown?.launched ? (
              <div className="rounded-2xl border border-crimson/40 bg-crimson/10 px-4 py-3 text-sm font-medium text-white">
                Veerya Charya v1.0.0 is now live on Indus Appstore and GitHub Releases.
              </div>
            ) : (
              <div>
                <div
                  className="grid grid-cols-4 gap-2.5 sm:gap-3"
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
                      className="rounded-2xl border border-white/12 bg-surface px-2 py-3 text-center"
                    >
                      <span className="block font-mono text-2xl font-bold tracking-tight text-white tabular-nums sm:text-3xl">
                        {unit.val}
                      </span>
                      <span className="mt-1 block text-[11px] font-semibold uppercase tracking-wider text-white/50">
                        {unit.label}
                      </span>
                    </div>
                  ))}
                </div>
                <p className="mt-2.5 text-xs text-white/55">
                  Indus Appstore release: <strong className="text-white/85">December 15, 2026 · 11:48 AM IST</strong>
                </p>
              </div>
            )}
          </div>

          {/* Primary & Secondary CTAs */}
          <div className="mt-8 flex flex-wrap items-center gap-3">
            <a
              href={LINKS.indusStore}
              className={cn(buttonVariants({ variant: "primary", size: "lg" }))}
            >
              <Download className="h-4 w-4" aria-hidden="true" />
              <span>Download on Indus Appstore</span>
            </a>

            <a
              href={LINKS.githubRepo}
              target="_blank"
              rel="noopener noreferrer"
              className={cn(buttonVariants({ variant: "glass", size: "lg" }))}
            >
              <Github className="h-4 w-4" aria-hidden="true" />
              <span>Star / Download on GitHub</span>
            </a>

            <button
              type="button"
              onClick={downloadLaunchCalendar}
              className={cn(buttonVariants({ variant: "ghost", size: "md" }))}
              title="Save December 15 launch reminder"
            >
              <CalendarPlus className="h-4 w-4" aria-hidden="true" />
              <span>Remind me</span>
            </button>
          </div>

          <p className="mt-3 text-xs text-white/55">
            Free to start &middot; Direct APK &amp; open-source code on GitHub &middot;{" "}
            <span className="text-gold">Optional Veerya Pro trial inside</span>
          </p>
        </motion.div>

        <div className="lg:col-span-5">
          <HeroPhoneScene />
        </div>
      </div>
    </section>
  );
}
