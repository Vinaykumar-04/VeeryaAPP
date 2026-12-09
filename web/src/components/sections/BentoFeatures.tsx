"use client";

import * as React from "react";
import gsap from "gsap";
import { ScrollTrigger } from "gsap/ScrollTrigger";
import { Dumbbell, Flame, HeartPulse, Utensils } from "lucide-react";

gsap.registerPlugin(ScrollTrigger);

const PILLARS = [
  {
    name: "Charya — Habits & Streaks",
    Icon: Flame,
    description:
      "Schedule daily, weekly-target, or custom-day rituals with automatic streak tracking, live completion gauges, and your daily checklist.",
  },
  {
    name: "Fuel — Katch-McArdle Macros",
    Icon: Utensils,
    description:
      "Calculate Cut, Bulk, Fat Loss, or Maintenance targets. Log meals by category and monitor protein, carbs, and fats with 7-day averages.",
  },
  {
    name: "Train — Workouts & Steps",
    Icon: Dumbbell,
    description:
      "Log strength sets, reps, and weights in seconds, run quick bodyweight routines, and stay consistent with daily movement goals.",
  },
  {
    name: "Wellness & Aacharya AI",
    Icon: HeartPulse,
    description:
      "Track sleep, hydration, mood, and journal reflections alongside personal milestones and optional Aacharya AI guidance.",
  },
];

export function BentoFeatures() {
  const sectionRef = React.useRef<HTMLElement>(null);

  React.useEffect(() => {
    const prefersReduced = window.matchMedia(
      "(prefers-reduced-motion: reduce)"
    ).matches;
    if (prefersReduced || !sectionRef.current) return;

    const ctx = gsap.context(() => {
      gsap.from(".pillar-card", {
        y: 20,
        opacity: 0,
        duration: 0.55,
        stagger: 0.08,
        ease: "power3.out",
        scrollTrigger: {
          trigger: sectionRef.current,
          start: "top 82%",
          once: true,
        },
      });
    }, sectionRef);

    return () => ctx.revert();
  }, []);

  return (
    <section
      id="features"
      ref={sectionRef}
      className="mx-auto max-w-6xl px-4 py-24 sm:px-6"
    >
      <div className="mx-auto mb-14 max-w-2xl text-center">
        <h2 className="font-serif text-3xl font-bold tracking-tight text-white sm:text-4xl">
          Four core systems. Zero clutter.
        </h2>
        <p className="mt-3 text-base leading-relaxed text-white/65">
          Every module opens in one tap and feeds your daily timeline without
          ads or noise.
        </p>
      </div>

      <div className="grid grid-cols-1 gap-5 md:grid-cols-2">
        {PILLARS.map((pillar) => {
          const Icon = pillar.Icon;
          return (
            <div
              key={pillar.name}
              className="pillar-card rounded-2xl border border-white/12 bg-surface p-7 transition-colors duration-200 hover:border-crimson/45"
            >
              <div className="mb-5 flex h-10 w-10 items-center justify-center rounded-xl border border-white/10 bg-surface-elevated text-crimson-bright">
                <Icon className="h-5 w-5" aria-hidden="true" />
              </div>
              <h3 className="font-serif text-xl font-semibold tracking-tight text-white">
                {pillar.name}
              </h3>
              <p className="mt-2.5 text-sm leading-relaxed text-white/70">
                {pillar.description}
              </p>
            </div>
          );
        })}
      </div>
    </section>
  );
}
