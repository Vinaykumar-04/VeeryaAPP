"use client";

import * as React from "react";
import Link from "next/link";
import { ArrowUpRight, X } from "lucide-react";
import { withBasePath } from "@/lib/assets";
import { ApkDownloadLink } from "@/components/ui/apk-download-link";
import { LINKS } from "@/lib/assets";

const DRAWER_LINKS = [
  { label: "HOME", href: "/" },
  { label: "MODULES", href: "/#modules" },
  { label: "DOWNLOAD", href: "/#download" },
  { label: "PRICING", href: "/pricing" },
  { label: "ABOUT", href: "/about" },
  { label: "CONTACT", href: "/contact" },
];

export function Navbar() {
  const [open, setOpen] = React.useState(false);
  const [scrolled, setScrolled] = React.useState(false);

  React.useEffect(() => {
    let rafId = 0;
    const onScroll = () => {
      if (rafId) return;
      rafId = window.requestAnimationFrame(() => {
        const next = window.scrollY > 360;
        setScrolled((prev) => (prev === next ? prev : next));
        rafId = 0;
      });
    };
    window.addEventListener("scroll", onScroll, { passive: true });
    return () => {
      window.removeEventListener("scroll", onScroll);
      if (rafId) window.cancelAnimationFrame(rafId);
    };
  }, []);

  React.useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") setOpen(false);
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, []);

  return (
    <>
      <header className="relative z-40 w-full border-b border-white/10 bg-black/85 backdrop-blur-md">
        <div className="mx-auto flex h-20 max-w-7xl items-center justify-between px-5 sm:px-8">
          <Link
            href="/"
            className="flex items-center gap-2.5 font-display text-2xl uppercase tracking-tight text-white transition-colors hover:text-crimson-bright"
          >
            <img
              src={withBasePath("/assets/logo.png")}
              alt="Veerya Charya logo"
              className="h-9 w-9 rounded-md object-contain"
            />
            <span>VEERYA CHARYA</span>
          </Link>

          <button
            type="button"
            onClick={() => setOpen(true)}
            aria-label="Open menu"
            aria-expanded={open}
            className="font-display text-xl uppercase tracking-wide text-crimson-bright transition-opacity hover:opacity-80 cursor-pointer"
          >
            MENU
          </button>
        </div>
      </header>

      {/* Pinned vertical MENU tab after scrolling past hero */}
      {scrolled && !open ? (
        <button
          type="button"
          onClick={() => setOpen(true)}
          aria-label="Open menu"
          className="fixed right-0 top-1/2 z-40 hidden -translate-y-1/2 border border-r-0 border-crimson-bright/60 bg-black px-2 py-4 font-display text-sm uppercase tracking-widest text-crimson-bright transition-colors hover:bg-crimson-bright hover:text-black md:block cursor-pointer"
          style={{ writingMode: "vertical-rl" }}
        >
          MENU
        </button>
      ) : null}

      {/* Jet Black Primary + Red Secondary Slide-Over Menu Drawer */}
      {open ? (
        <div className="fixed inset-0 z-50 flex justify-end bg-black/85">
          <div
            role="dialog"
            aria-modal="true"
            aria-label="Navigation menu"
            className="flex h-full w-full max-w-xl flex-col justify-between overflow-y-auto border-l border-crimson-bright/35 bg-black p-6 text-white sm:rounded-bl-3xl sm:p-10"
          >
            <div>
              <div className="flex items-center justify-between border-b border-white/15 pb-5">
                <span className="font-display text-xl uppercase tracking-tight text-white">
                  VEERYA CHARYA
                </span>
                <button
                  type="button"
                  onClick={() => setOpen(false)}
                  aria-label="Close menu"
                  className="inline-flex items-center gap-1.5 font-display text-xl uppercase tracking-wide text-crimson-bright hover:opacity-75 cursor-pointer"
                >
                  <span>CLOSE</span>
                  <X className="h-5 w-5" aria-hidden="true" />
                </button>
              </div>

              <nav className="mt-8 flex flex-col gap-2" aria-label="Primary">
                {DRAWER_LINKS.map((item) => (
                  <Link
                    key={item.href}
                    href={item.href}
                    onClick={() => setOpen(false)}
                    className="font-display text-4xl uppercase leading-none tracking-tight text-white transition-all hover:translate-x-2 hover:text-crimson-bright sm:text-5xl"
                  >
                    {item.label}
                  </Link>
                ))}
              </nav>

              <div className="mt-10 border-t border-white/15 pt-4">
                <p className="mb-3 text-xs font-semibold uppercase tracking-widest text-crimson-bright">
                  Official Releases
                </p>
                <div className="divide-y divide-white/15 border-y border-white/15">
                  <ApkDownloadLink
                    source="navbar-drawer"
                    onClick={() => setOpen(false)}
                    className="flex items-center justify-between py-3 text-sm font-medium text-white/85 hover:text-crimson-bright"
                  >
                    <span className="tabular-nums">Direct Android APK (v1.0.0 &middot; 7.0 MB)</span>
                    <span className="inline-flex items-center gap-1 font-semibold text-crimson-bright">
                      Download <ArrowUpRight className="h-4 w-4" />
                    </span>
                  </ApkDownloadLink>
                  <a
                    href={LINKS.githubReleases}
                    target="_blank"
                    rel="noopener noreferrer"
                    onClick={() => setOpen(false)}
                    className="flex items-center justify-between py-3 text-sm font-medium text-white/85 hover:text-crimson-bright"
                  >
                    <span>GitHub Releases (v1.0.0) · Indus In Review</span>
                    <span className="inline-flex items-center gap-1 font-semibold text-crimson-bright">
                      Open <ArrowUpRight className="h-4 w-4" />
                    </span>
                  </a>
                </div>
              </div>
            </div>

            <div className="mt-8 flex flex-wrap gap-x-5 gap-y-2 border-t border-white/15 pt-5 text-xs font-medium text-white/65">
              <Link href="/privacy" onClick={() => setOpen(false)} className="hover:text-white">
                Privacy Policy
              </Link>
              <Link href="/terms" onClick={() => setOpen(false)} className="hover:text-white">
                Terms &amp; Conditions
              </Link>
              <Link href="/refund" onClick={() => setOpen(false)} className="hover:text-white">
                Refund Policy
              </Link>
            </div>
          </div>
        </div>
      ) : null}
    </>
  );
}
