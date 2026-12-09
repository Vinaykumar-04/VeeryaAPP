"use client";

import { Code2, Cpu, Flame, Lock, Sparkles, Tag } from "lucide-react";
import { Marquee } from "@/components/magicui/marquee";

const TRUST_ITEMS = [
  { icon: Tag, label: "v1.0.0 Production Release", detail: "Dec 15, 2026" },
  { icon: Code2, label: "Open Source on GitHub", detail: "Inspectable Kotlin & Compose" },
  { icon: Cpu, label: "Native Android", detail: "Jetpack Compose + Material 3" },
  { icon: Flame, label: "Pure OLED Black", detail: "Obsidian Liquid Glass" },
  { icon: Lock, label: "Local-First Privacy", detail: "Optional Cloud Firestore Sync" },
  { icon: Sparkles, label: "Aacharya AI", detail: "Built-in discipline guidance" },
];

export function TrustMarquee() {
  return (
    <div className="border-y border-white/10 bg-surface/50 py-5">
      <div className="mx-auto max-w-6xl px-4 sm:px-6">
        <Marquee pauseOnHover className="[--duration:34s]">
          {TRUST_ITEMS.map((item) => {
            const Icon = item.icon;
            return (
              <div
                key={item.label}
                className="flex items-center gap-3 rounded-full border border-white/10 bg-surface-elevated/80 px-4 py-2"
              >
                <Icon className="h-4 w-4 text-crimson-bright" aria-hidden="true" />
                <span className="text-xs font-semibold text-white">
                  {item.label}
                </span>
                <span className="text-xs text-white/50">{item.detail}</span>
              </div>
            );
          })}
        </Marquee>
      </div>
    </div>
  );
}
