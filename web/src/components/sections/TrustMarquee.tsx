"use client";

import { Marquee } from "@/components/magicui/marquee";

const TRUST_ITEMS = [
  "v1.0.0 Release · Dec 15, 2026",
  "Open Source on GitHub",
  "Native Kotlin & Jetpack Compose",
  "Katch-McArdle Macro Engine",
  "Local-First with Optional Cloud Sync",
  "Aacharya AI Coaching",
];

export function TrustMarquee() {
  return (
    <div className="border-y border-white/10 bg-surface/40 py-4">
      <div className="mx-auto max-w-6xl px-4 sm:px-6">
        <Marquee pauseOnHover className="[--duration:38s] [--gap:2.5rem]">
          {TRUST_ITEMS.map((item) => (
            <div key={item} className="flex items-center gap-6">
              <span className="text-xs font-medium tracking-wide text-white/65">
                {item}
              </span>
              <span
                aria-hidden="true"
                className="h-1 w-1 rounded-full bg-crimson/70"
              />
            </div>
          ))}
        </Marquee>
      </div>
    </div>
  );
}
