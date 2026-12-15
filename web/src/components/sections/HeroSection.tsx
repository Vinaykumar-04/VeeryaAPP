"use client";

import * as React from "react";
import { motion, useReducedMotion } from "framer-motion";
import { ArrowUpRight, Download } from "lucide-react";
import { APK_FILENAME, LINKS, withBasePath } from "@/lib/assets";

const EASE_OUT: [number, number, number, number] = [0.16, 1, 0.3, 1];

export function HeroSection() {
  const [mounted, setMounted] = React.useState(false);
  const systemReducedMotion = useReducedMotion();

  React.useEffect(() => {
    setMounted(true);
  }, []);

  const reducedMotion = mounted && systemReducedMotion === true;

  return (
    <section className="border-b border-[#1A1A1A] bg-black">
      <div className="mx-auto grid max-w-6xl grid-cols-1 items-center gap-12 px-5 py-14 sm:px-8 sm:py-20 md:grid-cols-12 md:gap-10 lg:py-24">
        {/* Editorial Copy & Direct Release CTA */}
        <motion.div
          initial={reducedMotion ? false : { opacity: 0, y: 10 }}
          animate={{ opacity: 1, y: 0 }}
          transition={reducedMotion ? { duration: 0.1 } : { duration: 0.45, ease: EASE_OUT }}
          className="flex flex-col items-start md:col-span-7"
        >
          <div className="mb-6 inline-flex items-center gap-2.5 font-mono text-[11px] uppercase tracking-[0.18em] text-white/55">
            <span className="h-1.5 w-1.5 rounded-full bg-[#EF233C]" aria-hidden="true" />
            <span>v1.0.0 &bull; Android &bull; Offline-First</span>
          </div>

          <h1 className="text-4xl font-semibold tracking-tight text-white sm:text-5xl lg:text-6xl lg:leading-[1.04]">
            Train. Fuel. Discipline.
          </h1>

          <p className="mt-5 max-w-lg text-base leading-relaxed text-white/60 sm:text-lg">
            Strength splits, macro tracking, and daily habits unified in one
            fast, offline-first Android workspace.
          </p>

          <div className="mt-8 flex w-full flex-col items-stretch gap-3 sm:w-auto sm:flex-row sm:items-center sm:gap-5">
            <a
              href={LINKS.directApk}
              download={APK_FILENAME}
              className="inline-flex h-11 items-center justify-center gap-2.5 rounded-md bg-[#EF233C] px-5 font-mono text-xs font-semibold uppercase tracking-wider text-white transition-colors hover:bg-[#D11A2A] active:translate-y-px"
            >
              <Download className="h-3.5 w-3.5" aria-hidden="true" />
              <span>Download APK &mdash; 7.0 MB</span>
            </a>

            <a
              href={LINKS.githubReleases}
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex h-11 items-center justify-center gap-1.5 rounded-md border border-[#1A1A1A] bg-[#050505] px-4 font-mono text-xs uppercase tracking-wider text-white/70 transition-colors hover:border-[#2A2A2A] hover:text-white"
            >
              <span>GitHub Releases</span>
              <ArrowUpRight className="h-3.5 w-3.5" aria-hidden="true" />
            </a>
          </div>

          <div className="mt-10 grid w-full max-w-md grid-cols-3 border-t border-[#1A1A1A] pt-5 font-mono">
            <div>
              <p className="text-[10px] uppercase tracking-widest text-white/40">Build</p>
              <p className="mt-1 text-xs text-white/85">v1.0.0 Signed</p>
            </div>
            <div>
              <p className="text-[10px] uppercase tracking-widest text-white/40">Storage</p>
              <p className="mt-1 text-xs text-white/85">Local-First</p>
            </div>
            <div>
              <p className="text-[10px] uppercase tracking-widest text-white/40">Telemetry</p>
              <p className="mt-1 text-xs text-white/85">Zero Ads</p>
            </div>
          </div>
        </motion.div>

        {/* Crisp, Unclipped Device Frame */}
        <motion.div
          initial={reducedMotion ? false : { opacity: 0, y: 12 }}
          animate={{ opacity: 1, y: 0 }}
          transition={
            reducedMotion ? { duration: 0.1 } : { delay: 0.08, duration: 0.5, ease: EASE_OUT }
          }
          className="flex justify-center md:col-span-5 md:justify-end"
        >
          <div className="w-full max-w-[280px] rounded-[34px] border border-[#222222] bg-[#050505] p-2 sm:max-w-[300px]">
            <div className="overflow-hidden rounded-[26px] border border-[#1A1A1A] bg-black">
              <img
                src={withBasePath("/assets/newshots/Screenshot_20261215_000256.png")}
                alt="VeeryaCharya Home screen showing daily timeline, quick add, and daily rings"
                decoding="async"
                className="block aspect-[640/1422] h-auto w-full object-cover object-top"
              />
            </div>
          </div>
        </motion.div>
      </div>
    </section>
  );
}
