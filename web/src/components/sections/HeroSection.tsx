"use client";

import * as React from "react";
import { AnimatePresence, motion } from "framer-motion";
import { ChevronLeft, ChevronRight } from "lucide-react";
import { LINKS, withBasePath } from "@/lib/assets";
import { cn } from "@/lib/utils";

const TARGET_MS = new Date("2026-12-15T11:48:00+05:30").getTime();

const SLIDES = [
  {
    id: "home",
    title: "VEERYA CHARYA",
    subtitle: "DAILY TIMELINE & ORDERS",
    image: withBasePath("/assets/home.png"),
    badge: "V1.0",
  },
  {
    id: "charya",
    title: "CHARYA",
    subtitle: "HABITS & STREAK GAUGE",
    image: withBasePath("/assets/charya.png"),
  },
  {
    id: "train",
    title: "TRAIN",
    subtitle: "STRENGTH & BODYWEIGHT",
    image: withBasePath("/assets/train.jpg"),
  },
  {
    id: "fuel",
    title: "FUEL",
    subtitle: "KATCH-MCARDLE MACROS",
    image: withBasePath("/assets/fuel.jpg"),
  },
  {
    id: "wellness",
    title: "WELLNESS",
    subtitle: "SLEEP, WATER & MOOD",
    image: withBasePath("/assets/wellness.jpg"),
  },
];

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

function RollDigit({ value, suffix }: { value: string; suffix: string }) {
  return (
    <span className="inline-flex items-baseline">
      <span className="relative inline-block h-5 overflow-hidden align-bottom">
        <AnimatePresence mode="popLayout" initial={false}>
          <motion.span
            key={value}
            initial={{ y: 12, opacity: 0 }}
            animate={{ y: 0, opacity: 1 }}
            exit={{ y: -12, opacity: 0 }}
            transition={{ duration: 0.25, ease: [0.22, 1, 0.36, 1] }}
            className="inline-block font-mono text-xs font-bold tabular-nums text-white"
          >
            {value}
          </motion.span>
        </AnimatePresence>
      </span>
      <span className="font-mono text-[10px] text-crimson-bright">{suffix}</span>
    </span>
  );
}

export function HeroSection() {
  const [index, setIndex] = React.useState(0);
  const countdown = useCountdown();
  const active = SLIDES[index];

  const prev = () => setIndex((i) => (i - 1 + SLIDES.length) % SLIDES.length);
  const next = () => setIndex((i) => (i + 1) % SLIDES.length);

  return (
    <section className="relative flex min-h-[calc(100vh-5rem)] flex-col justify-between overflow-hidden pb-8 pt-2">
      {/* Dark Crimson Atmospheric Backdrop */}
      <div className="pointer-events-none absolute inset-0 z-0 overflow-hidden">
        <img
          src={active.image}
          alt=""
          aria-hidden="true"
          className="h-full w-full scale-110 object-cover opacity-20 blur-3xl transition-all duration-500"
        />
        <div className="absolute inset-0 bg-gradient-to-b from-black/80 via-black/65 to-black" />
      </div>

      {/* Left / Right Edge Arrow Controls (Desktop) */}
      <button
        type="button"
        onClick={prev}
        aria-label="Previous module"
        className="absolute left-4 top-1/2 z-20 hidden h-11 w-11 -translate-y-1/2 items-center justify-center rounded-full border border-white/15 bg-black/60 text-white/80 transition-colors hover:border-crimson-bright hover:text-crimson-bright md:flex cursor-pointer"
      >
        <ChevronLeft className="h-5 w-5" />
      </button>
      <button
        type="button"
        onClick={next}
        aria-label="Next module"
        className="absolute right-4 top-1/2 z-20 hidden h-11 w-11 -translate-y-1/2 items-center justify-center rounded-full border border-white/15 bg-black/60 text-white/80 transition-colors hover:border-crimson-bright hover:text-crimson-bright md:flex cursor-pointer"
      >
        <ChevronRight className="h-5 w-5" />
      </button>

      {/* Center Showcase Card + Overlapping Condensed H1 */}
      <div className="relative z-10 mx-auto flex w-full max-w-5xl flex-1 flex-col items-center justify-center px-5">
        <div className="relative flex w-full max-w-[300px] flex-col items-center sm:max-w-[340px]">
          <div className="w-full overflow-hidden rounded-2xl border border-white/15 bg-black shadow-2xl">
            <AnimatePresence mode="wait" initial={false}>
              <motion.img
                key={active.image}
                src={active.image}
                alt={`${active.title} screen in Veerya Charya Android app`}
                initial={{ opacity: 0, scale: 0.98 }}
                animate={{ opacity: 1, scale: 1 }}
                exit={{ opacity: 0, scale: 0.98 }}
                transition={{ duration: 0.25 }}
                className="aspect-[9/16] w-full object-cover object-top"
              />
            </AnimatePresence>
          </div>

          {/* Overlapping Giant Condensed Title */}
          <h1 className="-mt-7 text-center font-display text-5xl uppercase leading-none tracking-tight text-crimson-bright sm:-mt-9 sm:text-7xl">
            {active.title}
          </h1>

          {/* Split Micro-Metadata */}
          <div className="mt-3 flex w-full items-center justify-between gap-4 border-t border-white/15 pt-2.5 text-[11px] font-medium uppercase tracking-wider text-white/75">
            <span>{active.subtitle}</span>
            {countdown?.launched ? (
              <span className="font-mono text-crimson-bright">LIVE V1.0.0</span>
            ) : (
              <span className="inline-flex items-center gap-1.5" aria-label="Launch countdown">
                <RollDigit value={countdown?.days ?? "--"} suffix="D" />
                <RollDigit value={countdown?.hours ?? "--"} suffix="H" />
                <RollDigit value={countdown?.minutes ?? "--"} suffix="M" />
                <RollDigit value={countdown?.seconds ?? "--"} suffix="S" />
              </span>
            )}
          </div>

          {/* Minimal Symmetric CTAs: Jet Black Primary + Red Secondary */}
          <div className="mt-5 grid w-full grid-cols-2 gap-2.5">
            <a
              href={LINKS.indusStore}
              className="inline-flex h-10 items-center justify-center rounded-full border border-white/25 bg-black px-4 text-xs font-semibold uppercase tracking-wider text-white transition-colors hover:border-crimson-bright hover:text-crimson-bright"
            >
              Indus Appstore
            </a>
            <a
              href={LINKS.githubRepo}
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex h-10 items-center justify-center rounded-full border border-crimson-bright/60 bg-black px-4 text-xs font-semibold uppercase tracking-wider text-crimson-bright transition-colors hover:bg-crimson-bright hover:text-black"
            >
              GitHub
            </a>
          </div>
        </div>
      </div>

      {/* Bottom Thumbnail Strip + Mobile Arrows */}
      <div className="relative z-10 mx-auto mt-6 flex w-full max-w-7xl items-end justify-between px-5 sm:px-8">
        <div className="flex items-end gap-2" role="tablist" aria-label="Module selector">
          {SLIDES.map((slide, idx) => {
            const isActive = idx === index;
            return (
              <button
                key={slide.id}
                type="button"
                role="tab"
                aria-selected={isActive}
                onClick={() => setIndex(idx)}
                className={cn(
                  "group relative overflow-hidden rounded-lg border transition-all duration-200 cursor-pointer",
                  isActive
                    ? "h-16 w-12 border-crimson-bright"
                    : "h-12 w-10 border-white/20 opacity-65 hover:opacity-100"
                )}
              >
                <img
                  src={slide.image}
                  alt={slide.title}
                  className="h-full w-full object-cover object-top"
                />
                {isActive ? (
                  <span className="absolute inset-0 bg-crimson-bright/30" />
                ) : null}
                {slide.badge ? (
                  <span className="absolute left-1 top-1 rounded bg-crimson-bright px-1 text-[8px] font-bold uppercase text-black">
                    {slide.badge}
                  </span>
                ) : null}
              </button>
            );
          })}
        </div>

        <div className="flex items-center gap-2 md:hidden">
          <button
            type="button"
            onClick={prev}
            aria-label="Previous module"
            className="flex h-10 w-10 items-center justify-center rounded-full border border-white/20 bg-black/70 text-white cursor-pointer"
          >
            <ChevronLeft className="h-4 w-4" />
          </button>
          <button
            type="button"
            onClick={next}
            aria-label="Next module"
            className="flex h-10 w-10 items-center justify-center rounded-full border border-white/20 bg-black/70 text-white cursor-pointer"
          >
            <ChevronRight className="h-4 w-4" />
          </button>
        </div>

        <p className="hidden text-[11px] font-medium uppercase tracking-widest text-white/50 md:block">
          DEC 15, 2026 &middot; 11:48 AM IST
        </p>
      </div>
    </section>
  );
}
