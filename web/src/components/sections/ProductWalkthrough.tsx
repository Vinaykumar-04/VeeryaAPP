"use client";

import * as React from "react";
import { AnimatePresence, motion } from "framer-motion";
import { Dumbbell, Flame, HeartPulse, Home, Utensils } from "lucide-react";
import { withBasePath } from "@/lib/assets";
import { cn } from "@/lib/utils";

const SCREENS = [
  {
    id: "home",
    label: "Home",
    icon: Home,
    title: "Daily Timeline & Orders",
    description:
      "Start every day with a unified timeline. Log a workout, meal, or step count in one tap and check off your daily orders.",
    highlights: [
      "Calendar strip with instant day switching",
      "One-tap Train, Meal, and Steps actions",
      "Explore and Aacharya AI quick access",
    ],
    image: withBasePath("/assets/newshots/Screenshot_20261215_000256.png"),
  },
  {
    id: "charya",
    label: "Charya",
    icon: Flame,
    title: "Rituals & Streak Gauge",
    description:
      "Anchor your routine with daily, weekly-target, or custom-day rituals. A live completion gauge keeps momentum visible.",
    highlights: [
      "Daily, weekly, and custom weekday schedules",
      "Automatic streak tracking",
      "Focused ritual creation flow",
    ],
    image: withBasePath("/assets/newshots/Screenshot_20261215_000412.png"),
  },
  {
    id: "train",
    label: "Train",
    icon: Dumbbell,
    title: "Strength & Bodyweight Sessions",
    description:
      "Track sets, reps, and weights in seconds or launch quick bodyweight workouts when away from the gym.",
    highlights: [
      "Structured set, rep, and load logging",
      "Quick bodyweight workout suggestions",
      "Synced directly to your daily timeline",
    ],
    image: withBasePath("/assets/newshots/Screenshot_20261215_000524.png"),
  },
  {
    id: "fuel",
    label: "Fuel",
    icon: Utensils,
    title: "Katch-McArdle Calorie & Macro Engine",
    description:
      "Built-in Katch-McArdle calculator adapts to Cut, Bulk, Fat Loss, or Maintenance goals with meal logs and 7-day averages.",
    highlights: [
      "Calorie and protein/carb/fat macro rings",
      "Meal logging organized by time of day",
      "7-day consistency averages",
    ],
    image: withBasePath("/assets/newshots/Screenshot_20261215_000615.png"),
  },
  {
    id: "wellness",
    label: "Wellness",
    icon: HeartPulse,
    title: "Sleep, Hydration & Mood Check-Ins",
    description:
      "Pair physical training with recovery. Log sleep hours, water intake, mood state, and private journal notes.",
    highlights: [
      "Sleep duration and hydration tracking",
      "Daily mood check-ins and journal notes",
      "Feeds cross-module Insights",
    ],
    image: withBasePath("/assets/newshots/Screenshot_20261215_000645.png"),
  },
];

export function ProductWalkthrough() {
  const [activeId, setActiveId] = React.useState(SCREENS[0].id);
  const active = SCREENS.find((s) => s.id === activeId) ?? SCREENS[0];

  return (
    <section
      id="walkthrough"
      className="border-t border-white/10 bg-surface/30 py-24"
    >
      <div className="mx-auto max-w-6xl px-4 sm:px-6">
        <div className="mx-auto mb-10 max-w-2xl text-center">
          <h2 className="font-serif text-3xl font-bold tracking-tight text-white sm:text-4xl">
            Inside Veerya Charya v1.0.0
          </h2>
          <p className="mt-3 text-base text-white/65">
            Select a module to inspect real screens from the release build.
          </p>
        </div>

        <div
          role="tablist"
          aria-label="App modules"
          className="mb-10 flex flex-wrap justify-center gap-2"
        >
          {SCREENS.map((screen) => {
            const Icon = screen.icon;
            const isSelected = screen.id === activeId;
            return (
              <button
                key={screen.id}
                type="button"
                role="tab"
                aria-selected={isSelected}
                onClick={() => setActiveId(screen.id)}
                className={cn(
                  "inline-flex items-center gap-2 rounded-full border px-4 py-2 text-sm font-medium transition-colors cursor-pointer",
                  isSelected
                    ? "border-crimson bg-crimson text-white"
                    : "border-white/12 bg-surface text-white/65 hover:border-white/25 hover:text-white"
                )}
              >
                <Icon className="h-4 w-4" aria-hidden="true" />
                <span>{screen.label}</span>
              </button>
            );
          })}
        </div>

        <div className="grid grid-cols-1 items-center gap-10 rounded-3xl border border-white/12 bg-surface p-6 sm:p-12 lg:grid-cols-12">
          <div className="lg:col-span-6">
            <AnimatePresence mode="wait" initial={false}>
              <motion.div
                key={active.id}
                initial={{ opacity: 0, y: 10 }}
                animate={{ opacity: 1, y: 0 }}
                exit={{ opacity: 0, y: -10 }}
                transition={{ duration: 0.22 }}
              >
                <h3 className="font-serif text-2xl font-bold text-white sm:text-3xl">
                  {active.title}
                </h3>
                <p className="mt-4 text-base leading-relaxed text-white/70">
                  {active.description}
                </p>
                <ul className="mt-6 space-y-3">
                  {active.highlights.map((item) => (
                    <li
                      key={item}
                      className="flex items-start gap-3 text-sm text-white/80"
                    >
                      <span
                        aria-hidden="true"
                        className="mt-1.5 h-1.5 w-1.5 shrink-0 rounded-full bg-crimson-bright"
                      />
                      <span>{item}</span>
                    </li>
                  ))}
                </ul>
              </motion.div>
            </AnimatePresence>
          </div>

          <div className="flex justify-center lg:col-span-6">
            <div className="w-full max-w-[265px] rounded-[34px] border border-white/16 bg-black p-2.5">
              <AnimatePresence mode="wait" initial={false}>
                <motion.img
                  key={active.image}
                  src={active.image}
                  alt={`${active.label} screen in Veerya Charya Android app`}
                  loading="lazy"
                  decoding="async"
                  initial={{ opacity: 0, scale: 0.98 }}
                  animate={{ opacity: 1, scale: 1 }}
                  exit={{ opacity: 0, scale: 0.98 }}
                  transition={{ duration: 0.2 }}
                  className="block h-auto w-full rounded-[26px]"
                />
              </AnimatePresence>
            </div>
          </div>
        </div>
      </div>
    </section>
  );
}
