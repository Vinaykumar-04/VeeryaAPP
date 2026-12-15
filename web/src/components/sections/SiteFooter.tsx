"use client";

import Link from "next/link";
import { ArrowUpRight } from "lucide-react";
import { APK_FILENAME, LINKS } from "@/lib/assets";
import { ApkDownloadLink } from "@/components/ui/apk-download-link";

const INDEX_LINKS = [
  { label: "HOME", href: "/" },
  { label: "ABOUT", href: "/about" },
  { label: "PRICING", href: "/pricing" },
  { label: "CONTACT", href: "/contact" },
];

const MODULE_ROWS = [
  { name: "Charya — Daily Rituals & Streaks", href: "/#modules" },
  { name: "Fuel — Katch-McArdle Macro Engine", href: "/#modules" },
  { name: "Train — Strength & Bodyweight", href: "/#modules" },
  { name: "Wellness — Sleep, Hydration & Mood", href: "/#modules" },
];

export function SiteFooter() {
  return (
    <footer className="border-t border-crimson-bright/30 bg-black text-white">
      <div className="mx-auto max-w-7xl px-5 py-16 sm:px-8 sm:py-20">
        {/* Giant Condensed Index Links */}
        <div className="flex flex-col gap-1">
          {INDEX_LINKS.map((item) => (
            <Link
              key={item.href}
              href={item.href}
              className="w-fit font-display text-5xl uppercase leading-[0.95] tracking-tight text-white transition-all hover:translate-x-2 hover:text-crimson-bright sm:text-7xl"
            >
              {item.label}
            </Link>
          ))}
        </div>

        {/* Full-Width 1px Hairline Module Rows */}
        <div className="mt-14">
          <p className="mb-3 font-display text-xl uppercase tracking-wide text-crimson-bright">
            MODULES &amp; RELEASES
          </p>
          <div className="divide-y divide-white/15 border-y border-white/15">
            {MODULE_ROWS.map((row) => (
              <Link
                key={row.name}
                href={row.href}
                className="flex items-center justify-between py-3.5 text-sm font-medium text-white/85 transition-colors hover:text-crimson-bright"
              >
                <span>{row.name}</span>
                <span className="inline-flex items-center gap-1 font-semibold text-crimson-bright">
                  Explore <ArrowUpRight className="h-4 w-4" aria-hidden="true" />
                </span>
              </Link>
            ))}
            <ApkDownloadLink
              source="footer"
              className="flex items-center justify-between py-3.5 text-sm font-medium text-white/85 transition-colors hover:text-crimson-bright"
            >
              <span className="tabular-nums">Direct Signed APK ({APK_FILENAME} &middot; v1.0.0)</span>
              <span className="inline-flex items-center gap-1 font-semibold text-crimson-bright">
                Download <ArrowUpRight className="h-4 w-4" aria-hidden="true" />
              </span>
            </ApkDownloadLink>
          </div>
        </div>

        {/* Symmetrical 3-Column Compliance & Contact Grid */}
        <div className="mt-16 grid grid-cols-1 gap-8 border-t border-white/15 pt-10 text-xs font-medium text-white/65 md:grid-cols-3">
          <div className="space-y-1.5">
            <p className="font-display text-lg uppercase text-crimson-bright">
              VINAY KUMAR V
            </p>
            <p>App: Veerya Charya (com.aistudio.veeryacharya.kvnrqt)</p>
            <p>Address: Hyderabad, Telangana, India</p>
            <p>
              Email:{" "}
              <a
                href={LINKS.supportEmail}
                className="text-white/85 underline underline-offset-2 hover:text-crimson-bright"
              >
                vinayvadla2580@gmail.com
              </a>
            </p>
          </div>

          <div className="flex flex-col items-start justify-between gap-4 md:items-center md:text-center">
            <div className="flex flex-wrap gap-5 font-semibold text-white/85">
              <Link href="/#download" className="hover:text-crimson-bright">
                Indus Appstore (In Review)
              </Link>
              <a
                href={LINKS.githubReleases}
                target="_blank"
                rel="noopener noreferrer"
                className="hover:text-crimson-bright"
              >
                GitHub Releases
              </a>
            </div>
            <button
              type="button"
              onClick={() => window.scrollTo({ top: 0, behavior: "smooth" })}
              className="font-display text-sm uppercase tracking-wider text-crimson-bright hover:opacity-75 cursor-pointer"
            >
              BACK TO TOP &uarr;
            </button>
          </div>

          <div className="flex flex-col gap-1.5 md:items-end md:text-right">
            <Link href="/privacy" className="hover:text-white">
              Privacy Policy
            </Link>
            <Link href="/terms" className="hover:text-white">
              Terms &amp; Conditions
            </Link>
            <Link href="/refund" className="hover:text-white">
              Refund &amp; Cancellation Policy
            </Link>
            <button
              type="button"
              onClick={() =>
                window.dispatchEvent(new CustomEvent("veerya:open-cookie-prefs"))
              }
              className="cursor-pointer hover:text-white md:text-right"
            >
              Cookie Preferences
            </button>
          </div>
        </div>
      </div>
    </footer>
  );
}
