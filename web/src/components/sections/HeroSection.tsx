"use client";

import * as React from "react";
import { motion, useReducedMotion } from "framer-motion";
import { Download, ArrowUpRight, Clock, ShieldCheck, Sparkles } from "lucide-react";
import { APK_FILENAME, LINKS, withBasePath } from "@/lib/assets";
import { HeroPhoneScene } from "@/components/three/HeroPhoneScene";

const EASE_OUT_EXPO: [number, number, number, number] = [0.16, 1, 0.3, 1];

export function HeroSection() {
  const [mounted, setMounted] = React.useState(false);
  const systemReducedMotion = useReducedMotion();

  React.useEffect(() => {
    setMounted(true);
  }, []);

  const reducedMotion = mounted && systemReducedMotion === true;

  return (
    <section className="relative flex min-h-[calc(100svh-5rem)] items-center overflow-hidden bg-black px-4 py-12 sm:px-8 sm:py-16">
      {/* Subtle animated ambient crimson aura + geometric grid */}
      <div aria-hidden="true" className="pointer-events-none absolute inset-0 overflow-hidden">
        <div className="absolute inset-0 bg-[radial-gradient(circle_at_30%_35%,rgba(239,35,60,0.14)_0%,rgba(12,12,17,0.4)_45%,transparent_72%)]" />
        <motion.div
          initial={false}
          animate={
            reducedMotion
              ? undefined
              : {
                  scale: [1, 1.09, 1],
                  opacity: [0.28, 0.48, 0.28],
                }
          }
          transition={{ duration: 7, repeat: Infinity, ease: "easeInOut" }}
          className="absolute -left-24 top-1/4 h-[420px] w-[420px] rounded-full bg-[radial-gradient(circle,rgba(239,35,60,0.24)_0%,transparent_70%)] blur-3xl will-change-transform"
        />
        <motion.div
          initial={false}
          animate={
            reducedMotion
              ? undefined
              : {
                  scale: [1.05, 0.96, 1.05],
                  opacity: [0.18, 0.32, 0.18],
                }
          }
          transition={{ duration: 9, repeat: Infinity, ease: "easeInOut" }}
          className="absolute -right-24 bottom-10 h-[360px] w-[360px] rounded-full bg-[radial-gradient(circle,rgba(209,26,42,0.22)_0%,transparent_72%)] blur-3xl will-change-transform"
        />
      </div>

      <div className="relative z-10 mx-auto grid w-full max-w-7xl grid-cols-1 items-center gap-12 lg:grid-cols-12 lg:gap-8">
        {/* Left / Center Kinetic Editorial Hero Column */}
        <div className="flex flex-col items-center text-center lg:col-span-7 lg:items-start lg:text-left">
          {/* Animated Emblem with Rotating Orbital Rings */}
          <motion.div
            initial={reducedMotion ? false : { opacity: 0, scale: 0.84 }}
            animate={{ opacity: 1, scale: 1 }}
            transition={reducedMotion ? { duration: 0.1 } : { duration: 0.65, ease: EASE_OUT_EXPO }}
            className="relative mb-6 flex h-28 w-28 items-center justify-center sm:h-32 sm:w-32"
          >
            {/* Outer slow-orbiting crimson ring */}
            <motion.span
              aria-hidden="true"
              animate={reducedMotion ? undefined : { rotate: 360 }}
              transition={{ duration: 24, repeat: Infinity, ease: "linear" }}
              className="absolute inset-0 rounded-full border border-dashed border-crimson-bright/45 will-change-transform"
            />
            {/* Inner counter-rotating arc accent */}
            <motion.span
              aria-hidden="true"
              animate={reducedMotion ? undefined : { rotate: -360 }}
              transition={{ duration: 16, repeat: Infinity, ease: "linear" }}
              className="absolute inset-2.5 rounded-full border border-white/10 border-t-crimson-bright/80 will-change-transform"
            />
            {/* Breathing crimson halo */}
            <motion.span
              aria-hidden="true"
              animate={
                reducedMotion
                  ? undefined
                  : { scale: [0.92, 1.08, 0.92], opacity: [0.35, 0.65, 0.35] }
              }
              transition={{ duration: 3.6, repeat: Infinity, ease: "easeInOut" }}
              className="absolute inset-4 rounded-full bg-crimson-bright/20 blur-md will-change-transform"
            />
            <motion.img
              src={withBasePath("/assets/logo.png")}
              alt="Veerya Charya emblem"
              decoding="async"
              animate={reducedMotion ? undefined : { y: [0, -4, 0] }}
              transition={{ duration: 4.2, repeat: Infinity, ease: "easeInOut" }}
              className="relative z-10 h-20 w-20 object-contain drop-shadow-[0_0_20px_rgba(239,35,60,0.45)] sm:h-24 sm:w-24 will-change-transform"
            />
          </motion.div>

          {/* Live Status Pill with Pulsing Beacon */}
          <motion.div
            initial={reducedMotion ? false : { opacity: 0, y: 12 }}
            animate={{ opacity: 1, y: 0 }}
            transition={
              reducedMotion ? { duration: 0.1 } : { delay: 0.08, duration: 0.5, ease: EASE_OUT_EXPO }
            }
            className="mb-4 inline-flex items-center gap-2 rounded-full border border-crimson-bright/50 bg-crimson/15 px-3.5 py-1.5 text-[10px] font-semibold uppercase tracking-[0.2em] text-crimson-bright sm:text-[11px] sm:tracking-[0.22em]"
          >
            <span className="relative flex h-2 w-2" aria-hidden="true">
              {!reducedMotion ? (
                <motion.span
                  animate={{ scale: [1, 2.2], opacity: [0.85, 0] }}
                  transition={{ duration: 1.6, repeat: Infinity, ease: "easeOut" }}
                  className="absolute inline-flex h-full w-full rounded-full bg-crimson-bright"
                />
              ) : null}
              <span className="relative inline-flex h-2 w-2 rounded-full bg-crimson-bright" />
            </span>
            <span>v1.0.0 IS LIVE &middot; OUT NOW &bull; DOWNLOAD FREE</span>
          </motion.div>

          {/* Staggered Kinetic Headline */}
          <h1 className="font-display text-[clamp(2.65rem,8.5vw,5rem)] uppercase leading-[0.93] tracking-tight text-white">
            <span className="block overflow-hidden">
              <motion.span
                initial={reducedMotion ? false : { y: "100%", opacity: 0 }}
                animate={{ y: 0, opacity: 1 }}
                transition={
                  reducedMotion
                    ? { duration: 0.1 }
                    : { delay: 0.14, duration: 0.65, ease: EASE_OUT_EXPO }
                }
                className="block will-change-transform"
              >
                BUILD YOUR CHARYA.
              </motion.span>
            </span>
            <span className="block overflow-hidden">
              <motion.span
                initial={reducedMotion ? false : { y: "100%", opacity: 0 }}
                animate={{ y: 0, opacity: 1 }}
                transition={
                  reducedMotion
                    ? { duration: 0.1 }
                    : { delay: 0.24, duration: 0.65, ease: EASE_OUT_EXPO }
                }
                className="block text-crimson-bright will-change-transform"
              >
                OWN EVERY DAY.
              </motion.span>
            </span>
          </h1>

          {/* Subtitle */}
          <motion.p
            initial={reducedMotion ? false : { opacity: 0, y: 14 }}
            animate={{ opacity: 1, y: 0 }}
            transition={
              reducedMotion ? { duration: 0.1 } : { delay: 0.34, duration: 0.55, ease: EASE_OUT_EXPO }
            }
            className="mt-5 max-w-xl text-sm leading-relaxed text-white/75 sm:text-base"
          >
            Habits, automatic streaks, Katch-McArdle macros, 3D muscle readiness,
            strength training, and daily wellness in one focused Android app.
          </motion.p>

          {/* Primary Download Stage with Passing Light Shimmer */}
          <motion.div
            initial={reducedMotion ? false : { opacity: 0, y: 16 }}
            animate={{ opacity: 1, y: 0 }}
            transition={
              reducedMotion ? { duration: 0.1 } : { delay: 0.42, duration: 0.55, ease: EASE_OUT_EXPO }
            }
            className="mt-8 flex w-full max-w-md flex-col items-center lg:items-start"
          >
            <motion.a
              href={LINKS.directApk}
              download={APK_FILENAME}
              whileHover={reducedMotion ? undefined : { scale: 1.02 }}
              whileTap={reducedMotion ? undefined : { scale: 0.98 }}
              className="group relative inline-flex min-h-[52px] w-full max-w-sm items-center justify-center gap-2.5 overflow-hidden rounded-full border border-crimson-bright bg-crimson px-7 py-3.5 text-xs font-semibold uppercase tracking-wider text-white shadow-[0_0_32px_rgba(239,35,60,0.45)] transition-colors hover:bg-crimson-bright"
            >
              {!reducedMotion ? (
                <motion.span
                  aria-hidden="true"
                  animate={{ x: ["-140%", "240%"] }}
                  transition={{
                    duration: 2.8,
                    repeat: Infinity,
                    repeatDelay: 2.2,
                    ease: "easeInOut",
                  }}
                  className="pointer-events-none absolute inset-y-0 left-0 w-1/3 -skew-x-12 bg-gradient-to-r from-transparent via-white/30 to-transparent"
                />
              ) : null}
              <Download className="relative z-10 h-4 w-4" aria-hidden="true" />
              <span className="relative z-10">Download APK Now (v1.0.0 &bull; 7 MB)</span>
            </motion.a>

            <p className="mt-3 text-xs font-medium tracking-wide text-white/75">
              No ads. No subscriptions. Install and start your Charya today.
            </p>

            {/* Quick Feature + Release Badges */}
            <div className="mt-4 flex flex-wrap items-center justify-center gap-2.5 lg:justify-start">
              <a
                href={LINKS.githubReleases}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex items-center gap-1 rounded-full border border-white/15 bg-black px-3.5 py-1.5 text-[11px] font-semibold uppercase tracking-wider text-white/80 transition-colors hover:border-crimson-bright hover:text-crimson-bright"
              >
                <span>Release v1.0.0</span>
                <ArrowUpRight className="h-3 w-3" aria-hidden="true" />
              </a>
              <span className="inline-flex items-center gap-1.5 rounded-full border border-white/15 bg-surface px-3.5 py-1.5 text-[11px] font-medium uppercase tracking-wider text-white/65">
                <Clock className="h-3 w-3 text-amber-400" aria-hidden="true" />
                Indus Appstore (In Review)
              </span>
              <span className="inline-flex items-center gap-1.5 rounded-full border border-white/15 bg-surface px-3.5 py-1.5 text-[11px] font-medium uppercase tracking-wider text-white/65">
                <ShieldCheck className="h-3 w-3 text-crimson-bright" aria-hidden="true" />
                Signed APK
              </span>
              <span className="inline-flex items-center gap-1.5 rounded-full border border-white/15 bg-surface px-3.5 py-1.5 text-[11px] font-medium uppercase tracking-wider text-white/65">
                <Sparkles className="h-3 w-3 text-amber-400" aria-hidden="true" />
                5 Hidden Seals
              </span>
            </div>
          </motion.div>
        </div>

        {/* Right Interactive 3D Floating Phone Preview */}
        <motion.div
          initial={reducedMotion ? false : { opacity: 0, y: 24, scale: 0.96 }}
          animate={{ opacity: 1, y: 0, scale: 1 }}
          transition={
            reducedMotion ? { duration: 0.1 } : { delay: 0.28, duration: 0.75, ease: EASE_OUT_EXPO }
          }
          className="lg:col-span-5"
        >
          <HeroPhoneScene />
        </motion.div>
      </div>
    </section>
  );
}
