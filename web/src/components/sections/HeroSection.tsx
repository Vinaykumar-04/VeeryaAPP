"use client";

import * as React from "react";
import { motion, useReducedMotion } from "framer-motion";
import { Download, ArrowUpRight, Clock, CheckCircle2 } from "lucide-react";
import { APK_FILENAME, LINKS, withBasePath } from "@/lib/assets";
import { ApkDownloadLink } from "@/components/ui/apk-download-link";

export function HeroSection() {
  const [mounted, setMounted] = React.useState(false);
  const [downloadClicked, setDownloadClicked] = React.useState(false);
  const systemReducedMotion = useReducedMotion();

  React.useEffect(() => {
    setMounted(true);
  }, []);

  const prefersReducedMotion = mounted && systemReducedMotion === true;

  return (
    <section className="relative flex min-h-[calc(100svh-5rem)] flex-col items-center justify-center overflow-hidden bg-black px-4 py-12 text-center sm:px-8 sm:py-16">
      <div className="mx-auto flex w-full max-w-3xl flex-col items-center">
        {/* Uploaded Brand Logo Centerpiece */}
        <img
          src={withBasePath("/assets/logo.png")}
          alt="Veerya Charya emblem"
          decoding="async"
          className="mb-5 h-24 w-24 rounded-2xl object-contain sm:mb-6 sm:h-32 sm:w-32 lg:h-36 lg:w-36"
        />

        <p className="mb-3 text-[10px] font-semibold uppercase tracking-[0.2em] text-crimson-bright tabular-nums sm:mb-4 sm:text-[11px] sm:tracking-[0.22em]">
          v1.0.0 IS LIVE &middot; DIRECT ANDROID APK &middot; INDUS APPSTORE IN REVIEW
        </p>

        <h1 className="font-display text-[clamp(2.5rem,9vw,4.75rem)] uppercase leading-[0.94] tracking-tight text-white">
          BUILD YOUR CHARYA.
          <br />
          <span className="text-crimson-bright">OWN EVERY DAY.</span>
        </h1>

        <p className="mt-5 max-w-xl text-sm leading-relaxed text-white/75 sm:text-base">
          Habits, automatic streaks, Katch-McArdle macros, strength training,
          and daily wellness in one focused Android app.
        </p>

        <motion.div
          initial={prefersReducedMotion ? false : { opacity: 0, y: 8 }}
          animate={{ opacity: 1, y: 0 }}
          transition={
            prefersReducedMotion
              ? { duration: 0.1 }
              : { duration: 0.35, ease: [0.16, 1, 0.3, 1] }
          }
          className="relative z-10 mt-9 flex w-full max-w-md flex-col items-center"
        >
          <ApkDownloadLink
            source="hero"
            onClick={() => setDownloadClicked(true)}
            className="inline-flex h-12 w-full max-w-xs items-center justify-center gap-2.5 rounded-full border border-crimson-bright bg-crimson px-7 text-xs font-semibold uppercase tracking-wider text-white tabular-nums transition-colors hover:bg-crimson-bright active:scale-[0.98]"
          >
            <Download className="h-4 w-4" aria-hidden="true" />
            <span>Download APK (v1.0.0 &bull; 7.0 MB)</span>
          </ApkDownloadLink>

          {downloadClicked ? (
            <p
              role="status"
              className="mt-3 inline-flex items-center gap-1.5 rounded-full border border-crimson-bright/45 bg-crimson/15 px-3.5 py-1 text-xs font-medium text-white"
            >
              <CheckCircle2 className="h-3.5 w-3.5 text-crimson-bright" aria-hidden="true" />
              <span>Download started &mdash; open {APK_FILENAME} in Downloads to install.</span>
            </p>
          ) : (
            <p className="mt-3 text-xs font-medium tracking-wide text-white/70 tabular-nums">
              Released Now &bull; Direct Signed Android APK &bull; Free Download
            </p>
          )}

          <div className="mt-3.5 flex flex-wrap items-center justify-center gap-2.5">
            <span className="inline-flex items-center gap-1.5 rounded-full border border-white/12 bg-surface px-3 py-1 text-[11px] font-medium uppercase tracking-wider text-white/65">
              <Clock className="h-3 w-3 text-amber-400" aria-hidden="true" />
              Indus Appstore (In Review)
            </span>
            <a
              href={LINKS.githubReleases}
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex items-center gap-1 rounded-full border border-white/12 bg-black px-3 py-1 text-[11px] font-semibold uppercase tracking-wider text-white/80 tabular-nums transition-colors hover:border-crimson-bright hover:text-crimson-bright"
            >
              <span>Release v1.0.0</span>
              <ArrowUpRight className="h-3 w-3" aria-hidden="true" />
            </a>
          </div>
        </motion.div>
      </div>
    </section>
  );
}
