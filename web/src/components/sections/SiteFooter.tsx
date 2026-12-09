"use client";

import Link from "next/link";
import { LINKS } from "@/lib/assets";

export function SiteFooter() {
  return (
    <footer className="border-t border-white/10 bg-black">
      <div className="mx-auto max-w-6xl px-4 py-12 sm:px-6">
        <div className="grid grid-cols-1 gap-8 md:grid-cols-3">
          <div className="space-y-2 text-xs leading-relaxed text-white/60">
            <p className="font-serif text-base font-semibold text-white">
              Veerya Charya
            </p>
            <p>Legal Entity: [Legal Business Name]</p>
            <p>Address: [Full Business Address]</p>
            <p>
              Support:{" "}
              <a
                href={LINKS.supportEmail}
                className="text-white/80 underline underline-offset-2 hover:text-white"
              >
                vinayvadla2580@gmail.com
              </a>{" "}
              &middot; [Support Phone Number]
            </p>
          </div>

          <div className="space-y-2 text-xs">
            <p className="font-semibold uppercase tracking-wider text-white/80">
              Company
            </p>
            <ul className="space-y-1.5 text-white/60">
              <li>
                <Link href="/about" className="hover:text-white transition-colors">
                  About Us
                </Link>
              </li>
              <li>
                <Link href="/pricing" className="hover:text-white transition-colors">
                  Pricing
                </Link>
              </li>
              <li>
                <Link href="/contact" className="hover:text-white transition-colors">
                  Contact &amp; Grievance Officer
                </Link>
              </li>
              <li>
                <a
                  href={LINKS.githubRepo}
                  target="_blank"
                  rel="noopener noreferrer"
                  className="hover:text-white transition-colors"
                >
                  GitHub Repository
                </a>
              </li>
            </ul>
          </div>

          <div className="space-y-2 text-xs">
            <p className="font-semibold uppercase tracking-wider text-white/80">
              Legal &amp; Policies
            </p>
            <ul className="space-y-1.5 text-white/60">
              <li>
                <Link href="/privacy" className="hover:text-white transition-colors">
                  Privacy Policy
                </Link>
              </li>
              <li>
                <Link href="/terms" className="hover:text-white transition-colors">
                  Terms &amp; Conditions
                </Link>
              </li>
              <li>
                <Link href="/refund" className="hover:text-white transition-colors">
                  Refund &amp; Cancellation Policy
                </Link>
              </li>
              <li>
                <button
                  type="button"
                  onClick={() =>
                    window.dispatchEvent(new CustomEvent("veerya:open-cookie-prefs"))
                  }
                  className="cursor-pointer hover:text-white transition-colors"
                >
                  Cookie Preferences
                </button>
              </li>
            </ul>
          </div>
        </div>

        <div className="mt-10 flex flex-col items-center justify-between gap-3 border-t border-white/10 pt-6 text-xs text-white/45 sm:flex-row">
          <span>
            &copy; 2026 [Legal Business Name] &middot; Veerya Charya
            (com.aistudio.veeryacharya.kvnrqt)
          </span>
          <span>Available exclusively on Indus Appstore &amp; GitHub</span>
        </div>
      </div>
    </footer>
  );
}
