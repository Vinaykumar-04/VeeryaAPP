"use client";

import * as React from "react";
import Link from "next/link";
import { ArrowUpRight } from "lucide-react";
import { HeroPhoneScene } from "@/components/three/HeroPhoneScene";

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
  return (
    <section id="modules" className="border-t border-white/10 bg-black">
      {/* Act 2: 4-Quadrant Editorial Poster with 3D Interactive Centerpiece */}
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

          {/* Centerpiece: Interactive 3D Phone */}
          <div className="lg:col-span-4">
            <HeroPhoneScene />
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
