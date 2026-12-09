"use client";

import * as React from "react";
import Link from "next/link";
import { AnimatePresence, motion } from "framer-motion";
import { ArrowUpRight, ChevronLeft, ChevronRight } from "lucide-react";
import { withBasePath } from "@/lib/assets";
import { cn } from "@/lib/utils";

const SLIDES = [
  {
    id: "home",
    title: "HOME",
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

const MODULES = [
  {
    name: "Charya",
    tag: "Habits & Streaks",
    description:
      "Daily, weekly-target, and custom-day rituals with automatic streak tracking and live completion gauges.",
  },
  {
    name: "Fuel",
    tag: "Nutrition & Macros",
    description:
      "Katch-McArdle calorie and macro calculator for Cut, Bulk, Fat Loss, or Maintenance with 7-day averages.",
  },
  {
    name: "Train",
    tag: "Workouts & Steps",
    description:
      "Structured set, rep, and weight logging alongside quick bodyweight routines and daily step targets.",
  },
  {
    name: "Wellness",
    tag: "Recovery & Grow",
    description:
      "Sleep duration, hydration, mood check-ins, journal notes, and optional Aacharya AI guidance.",
  },
];

export function BentoFeatures() {
  const [index, setIndex] = React.useState(0);
  const active = SLIDES[index];

  const prev = () => setIndex((i) => (i - 1 + SLIDES.length) % SLIDES.length);
  const next = () => setIndex((i) => (i + 1) % SLIDES.length);

  return (
    <section id="modules" className="border-t border-white/10 bg-black">
      {/* Act 2: 4-Quadrant Editorial Poster with Interactive Screenshot Slideshow */}
      <div className="mx-auto max-w-7xl px-5 py-20 sm:px-8 sm:py-24">
        <div className="grid grid-cols-1 items-center gap-10 lg:grid-cols-12">
          {/* Left Quadrant */}
          <div className="flex flex-col justify-between gap-10 lg:col-span-4">
            <p className="text-xs font-semibold uppercase tracking-[0.2em] text-crimson-bright">
              NATIVE ANDROID &middot; KOTLIN &amp; COMPOSE
            </p>

            <div>
              <h2 className="font-display text-5xl uppercase leading-[0.9] tracking-tight text-crimson-bright sm:text-6xl">
                VEERYA
                <br />
                CHARYA
              </h2>
              <div className="my-5 h-px w-24 bg-crimson-bright" />
              <p className="max-w-sm text-sm leading-relaxed text-white/85">
                Built for daily discipline without ad clutter. Unifies rituals,
                macros, strength training, and recovery in one local-first
                Android workspace.
              </p>
            </div>
          </div>

          {/* Centerpiece: Interactive Screenshot Slideshow (Title cleanly below) */}
          <div className="flex flex-col items-center lg:col-span-4">
            <div className="relative flex w-full max-w-[270px] items-center justify-center">
              <button
                type="button"
                onClick={prev}
                aria-label="Previous module"
                className="absolute -left-12 top-1/2 z-20 hidden h-9 w-9 -translate-y-1/2 items-center justify-center rounded-full border border-white/20 bg-black text-white/80 transition-colors hover:border-crimson-bright hover:text-crimson-bright sm:flex cursor-pointer"
              >
                <ChevronLeft className="h-4 w-4" />
              </button>

              <div className="w-full overflow-hidden rounded-2xl border border-white/15 bg-black">
                <AnimatePresence mode="wait" initial={false}>
                  <motion.img
                    key={active.image}
                    src={active.image}
                    alt={`${active.title} screen in Veerya Charya Android app`}
                    initial={{ opacity: 0, scale: 0.98 }}
                    animate={{ opacity: 1, scale: 1 }}
                    exit={{ opacity: 0, scale: 0.98 }}
                    transition={{ duration: 0.22 }}
                    className="aspect-[9/19.5] w-full object-cover object-top"
                  />
                </AnimatePresence>
              </div>

              <button
                type="button"
                onClick={next}
                aria-label="Next module"
                className="absolute -right-12 top-1/2 z-20 hidden h-9 w-9 -translate-y-1/2 items-center justify-center rounded-full border border-white/20 bg-black text-white/80 transition-colors hover:border-crimson-bright hover:text-crimson-bright sm:flex cursor-pointer"
              >
                <ChevronRight className="h-4 w-4" />
              </button>
            </div>

            {/* Module Title & Subtitle cleanly below the screenshot */}
            <div className="mt-5 text-center">
              <h3 className="font-display text-4xl uppercase leading-none tracking-tight text-crimson-bright">
                {active.title}
              </h3>
              <p className="mt-1.5 text-[11px] font-medium uppercase tracking-widest text-white/65">
                {active.subtitle}
              </p>
            </div>

            {/* Thumbnail Strip */}
            <div
              className="mt-5 flex items-end justify-center gap-2"
              role="tablist"
              aria-label="Module selector"
            >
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
                      "relative overflow-hidden rounded-lg border transition-all duration-200 cursor-pointer",
                      isActive
                        ? "h-14 w-10 border-crimson-bright"
                        : "h-11 w-9 border-white/20 opacity-60 hover:opacity-100"
                    )}
                  >
                    <img
                      src={slide.image}
                      alt={slide.title}
                      className="h-full w-full object-cover object-top"
                    />
                    {isActive ? (
                      <span className="absolute inset-0 bg-crimson-bright/25" />
                    ) : null}
                    {slide.badge ? (
                      <span className="absolute left-0.5 top-0.5 rounded bg-crimson-bright px-1 text-[7px] font-bold uppercase text-black">
                        {slide.badge}
                      </span>
                    ) : null}
                  </button>
                );
              })}
            </div>
          </div>

          {/* Right Quadrant */}
          <div className="flex flex-col justify-between gap-10 lg:col-span-4 lg:items-end lg:text-right">
            <p className="text-xs font-semibold uppercase tracking-[0.2em] text-crimson-bright">
              INDUS APPSTORE &amp; GITHUB
            </p>

            <div className="flex flex-col items-start lg:items-end">
              <div
                aria-hidden="true"
                className="mb-4 h-4 w-4 bg-crimson-bright"
              />
              <p className="font-display text-2xl uppercase tracking-tight text-white">
                DEC 15, 2026 &middot; 11:48 IST
              </p>
              <p className="mt-1 text-xs text-white/65">
                Free core tracking &middot; Optional Veerya Pro inside
              </p>
              <div className="mt-4 flex gap-4 text-xs font-semibold uppercase tracking-wider text-crimson-bright">
                <Link
                  href="/pricing"
                  className="inline-flex items-center gap-1 hover:underline"
                >
                  Pricing <ArrowUpRight className="h-3.5 w-3.5" />
                </Link>
                <Link
                  href="/#download"
                  className="inline-flex items-center gap-1 hover:underline"
                >
                  Download <ArrowUpRight className="h-3.5 w-3.5" />
                </Link>
              </div>
            </div>
          </div>
        </div>

        {/* Symmetrical 2x2 Module Grid */}
        <div className="mt-20 grid grid-cols-1 gap-px overflow-hidden rounded-2xl border border-white/15 bg-white/15 md:grid-cols-2">
          {MODULES.map((mod) => (
            <div key={mod.name} className="bg-black p-7 sm:p-9">
              <div className="flex items-baseline justify-between gap-4">
                <h3 className="font-display text-3xl uppercase tracking-tight text-crimson-bright">
                  {mod.name}
                </h3>
                <span className="text-[11px] font-medium uppercase tracking-widest text-white/55">
                  {mod.tag}
                </span>
              </div>
              <p className="mt-3 text-sm leading-relaxed text-white/75">
                {mod.description}
              </p>
            </div>
          ))}
        </div>
      </div>
    </section>
  );
}
