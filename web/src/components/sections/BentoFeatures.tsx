"use client";

import * as React from "react";
import gsap from "gsap";
import { ScrollTrigger } from "gsap/ScrollTrigger";
import { Dumbbell, Flame, HeartPulse, Sparkles, Utensils } from "lucide-react";
import { BentoCard, BentoGrid } from "@/components/magicui/bento-grid";
import { BorderBeam } from "@/components/magicui/border-beam";

gsap.registerPlugin(ScrollTrigger);

export function BentoFeatures() {
  const sectionRef = React.useRef<HTMLElement>(null);

  React.useEffect(() => {
    const prefersReduced = window.matchMedia(
      "(prefers-reduced-motion: reduce)"
    ).matches;
    if (prefersReduced || !sectionRef.current) return;

    const ctx = gsap.context(() => {
      gsap.from(".bento-animate", {
        y: 24,
        opacity: 0,
        duration: 0.65,
        stagger: 0.08,
        ease: "power3.out",
        scrollTrigger: {
          trigger: sectionRef.current,
          start: "top 80%",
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
      className="mx-auto max-w-6xl px-4 py-20 sm:px-6"
    >
      <div className="mb-12 max-w-2xl">
        <h2 className="font-serif text-3xl font-bold tracking-tight text-white sm:text-4xl">
          Every daily system, unified in one Obsidian workspace.
        </h2>
        <p className="mt-3 text-base leading-relaxed text-white/70">
          Built without ad clutter or bloated feeds. Each module opens in one tap
          and feeds your daily timeline automatically.
        </p>
      </div>

      <BentoGrid>
        <div className="bento-animate relative rounded-2xl md:col-span-2">
          <BentoCard
            name="Charya — Habits & Automatic Streaks"
            tag="Core Rituals"
            Icon={Flame}
            className="h-full"
            description="Schedule daily, weekly-target, or custom-day rituals. Track live completion percentages with an interactive streak gauge and your Daily Orders checklist."
            background={
              <div className="absolute right-6 top-16 hidden w-56 rounded-xl border border-white/10 bg-black/70 p-3 sm:block">
                <div className="flex items-center justify-between text-[11px] text-white/60">
                  <span>Daily Completion</span>
                  <span className="font-mono text-crimson-bright tabular-nums">86%</span>
                </div>
                <div className="mt-2 h-1.5 w-full overflow-hidden rounded-full bg-white/10">
                  <div className="h-full w-[86%] rounded-full bg-crimson" />
                </div>
                <div className="mt-2.5 flex gap-1.5">
                  {["M", "T", "W", "T", "F", "S", "S"].map((d, idx) => (
                    <span
                      key={idx}
                      className={`grid h-6 w-6 place-items-center rounded-md text-[10px] font-semibold ${
                        idx < 6
                          ? "bg-crimson/20 text-crimson-bright border border-crimson/40"
                          : "bg-white/5 text-white/40"
                      }`}
                    >
                      {d}
                    </span>
                  ))}
                </div>
              </div>
            }
          />
          <BorderBeam size={240} duration={14} colorFrom="#EF233C" colorTo="#38BDF8" />
        </div>

        <div className="bento-animate">
          <BentoCard
            name="Fuel — Katch-McArdle Macros"
            tag="Nutrition"
            Icon={Utensils}
            className="h-full"
            description="Calculate tailored Cut, Bulk, Fat Loss, or Maintenance targets. Log meals by category and monitor protein, carbs, and fats with 7-day averages."
          />
        </div>

        <div className="bento-animate">
          <BentoCard
            name="Train & Daily Steps"
            tag="Strength"
            Icon={Dumbbell}
            className="h-full"
            description="Log sets, reps, and weights with clean history, pick bodyweight sessions, and hit daily movement targets."
          />
        </div>

        <div className="bento-animate">
          <BentoCard
            name="Wellness & Grow"
            tag="Recovery"
            Icon={HeartPulse}
            className="h-full"
            description="Check in on sleep duration, hydration, mood, and journal reflections alongside personal learning milestones."
          />
        </div>

        <div className="bento-animate">
          <BentoCard
            name="Aacharya AI & Cloud Sync"
            tag="Veerya Pro"
            Icon={Sparkles}
            className="h-full border-gold/30 hover:border-gold/60"
            description="Optional Veerya Pro unlocks Aacharya AI coaching, Cloud Firestore sync, expanded Insights, and Tapasya Gold themes."
          />
        </div>
      </BentoGrid>
    </section>
  );
}
