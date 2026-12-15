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
    <section className="border-b border-white/[0.08] bg-[#09090B]">
      <div className="mx-auto grid max-w-5xl grid-cols-1 items-center gap-12 px-6 py-20 md:grid-cols-12 md:gap-10 md:py-24">
        {/* Left Editorial Column */}
        <motion.div
          initial={reducedMotion ? false : { opacity: 0, y: 10 }}
          animate={{ opacity: 1, y: 0 }}
          transition={reducedMotion ? { duration: 0.1 } : { duration: 0.45, ease: EASE_OUT }}
          className="flex flex-col items-start md:col-span-7"
        >
          <p className="font-mono text-xs uppercase tracking-[0.14em] text-[#A1A1AA] tabular-nums">
            v1.0.0 &bull; Android
          </p>

          <h1 className="mt-4 text-4xl font-semibold leading-[1.12] tracking-[-0.03em] text-[#FAFAFA] sm:text-5xl lg:text-[3.5rem]">
            Train. Fuel. Discipline.
          </h1>

          <p className="mt-5 max-w-lg text-base leading-[1.6] text-[#A1A1AA]">
            Strength splits, macro tracking, and daily habits in one fast,
            offline-first Android workspace with zero ads.
          </p>

          <div className="mt-8 flex w-full flex-col items-stretch gap-3 sm:w-auto sm:flex-row sm:items-center sm:gap-4">
            <a
              href={LINKS.directApk}
              download={APK_FILENAME}
              className="inline-flex h-11 items-center justify-center gap-2 rounded-md bg-[#DC2626] px-5 text-sm font-medium text-[#FAFAFA] tabular-nums transition-colors hover:bg-[#EF4444]"
            >
              <Download className="h-4 w-4" strokeWidth={1.75} aria-hidden="true" />
              <span>Download APK &mdash; 7.0 MB</span>
            </a>

            <a
              href={LINKS.githubReleases}
              target="_blank"
              rel="noopener noreferrer"
              className="inline-flex h-11 items-center justify-center gap-1.5 rounded-md border border-white/[0.08] bg-[#111114] px-4 text-sm font-medium text-[#A1A1AA] transition-colors hover:border-white/20 hover:text-[#FAFAFA]"
            >
              <span>GitHub Releases</span>
              <ArrowUpRight className="h-4 w-4" strokeWidth={1.75} aria-hidden="true" />
            </a>
          </div>
        </motion.div>

        {/* Right Clean Device Frame */}
        <motion.div
          initial={reducedMotion ? false : { opacity: 0, y: 12 }}
          animate={{ opacity: 1, y: 0 }}
          transition={
            reducedMotion ? { duration: 0.1 } : { delay: 0.08, duration: 0.5, ease: EASE_OUT }
          }
          className="flex justify-center md:col-span-5 md:justify-end"
        >
          <div className="w-full max-w-[270px] rounded-[32px] border border-white/[0.08] bg-[#111114] p-2 sm:max-w-[285px]">
            <div className="overflow-hidden rounded-[24px] border border-white/[0.08] bg-[#000000]">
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
