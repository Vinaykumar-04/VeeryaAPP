"use client";

import * as React from "react";
import { Check, CheckCircle2 } from "lucide-react";
import { APK_FILENAME } from "@/lib/assets";
import { LINKS } from "@/lib/assets";
import { buttonVariants } from "@/components/ui/button";
import { AccordionItem } from "@/components/ui/accordion";
import { ApkDownloadLink } from "@/components/ui/apk-download-link";
import { cn } from "@/lib/utils";

const FAQS = [
  {
    question: "Where can I download Veerya Charya right now?",
    answer:
      "Veerya Charya v1.0.0 is officially released and ready to download directly from this site (VeeryaCharya-v1.0.0.apk, ~7 MB) or via GitHub Releases. Indus Appstore is currently in review.",
  },
  {
    question: "Will Veerya Charya expand to other app stores later?",
    answer:
      "Yes. Indus Appstore is currently in review and coming soon. After the v1.0.0 launch, we plan to evaluate additional store distributions based on community feedback.",
  },
  {
    question: "Is Veerya Charya free to use?",
    answer:
      "Yes. Core habit & streak tracking (Charya), Fuel calorie/macro logging, Train workouts, Wellness check-ins, and Steps are free. Optional Veerya Pro unlocks Aacharya AI coaching, Cloud Firestore sync, expanded Insights, and Tapasya Gold themes.",
  },
  {
    question: "How is my personal data stored and protected?",
    answer:
      "Core tracking works local-first on your device. If you sign in with Firebase Authentication (Google Sign-In or Phone OTP), your data syncs securely over HTTPS/TLS to Cloud Firestore. Pro subscriptions are processed by Razorpay without storing raw card or UPI credentials on our servers.",
  },
  {
    question: "How do I delete my account or request data removal?",
    answer:
      "You can request permanent deletion of your account and all associated cloud data anytime by emailing vinayvadla2580@gmail.com. Verified requests are processed within 7 business days.",
  },
];

export function DownloadAndFaq() {
  const [downloadStarted, setDownloadStarted] = React.useState(false);

  return (
    <section
      id="download"
      className="mx-auto max-w-6xl border-t border-white/10 px-5 py-20 sm:px-8 sm:py-24"
    >
      <div className="mx-auto mb-14 max-w-2xl text-center">
        <p className="mb-2 text-xs font-semibold uppercase tracking-[0.22em] text-crimson-bright">
          OUT NOW &bull; DOWNLOAD FREE
        </p>
        <h2 className="font-display text-4xl uppercase tracking-tight text-white sm:text-5xl">
          v1.0.0 IS LIVE &mdash; DOWNLOAD NOW
        </h2>
        <p className="mt-3 text-sm text-white/70">
          No ads. No subscriptions. Install and start your Charya today.
        </p>
      </div>

      <div className="grid grid-cols-1 gap-6 md:grid-cols-2">
        {/* Direct Android APK */}
        <div className="flex h-full flex-col justify-between rounded-2xl border border-crimson/45 bg-surface p-8">
          <div>
            <div className="flex items-center justify-between gap-2 text-xs">
              <span className="font-semibold uppercase tracking-wider text-crimson-bright">
                v1.0.0 Is Live
              </span>
              <span className="font-mono text-white/55 tabular-nums">7.04 MB &middot; {APK_FILENAME}</span>
            </div>

            <h3 className="mt-4 font-display text-3xl uppercase text-white">
              Direct Android APK
            </h3>
            <p className="mt-2 text-sm leading-relaxed text-white/70">
              One-click instant download of the official signed v1.0.0 Android
              APK right from this site for immediate installation.
            </p>

            <ul className="mt-6 space-y-2.5 text-sm text-white/80">
              {[
                `Signed v1.0.0 release APK (${APK_FILENAME})`,
                "Train, Fuel, Charya & interactive share card",
                "Supports Android 7.0+ devices",
              ].map((line) => (
                <li key={line} className="flex items-center gap-2.5">
                  <Check className="h-4 w-4 shrink-0 text-crimson-bright" aria-hidden="true" />
                  <span>{line}</span>
                </li>
              ))}
            </ul>
          </div>

          <div className="mt-8 space-y-3">
            <ApkDownloadLink
              source="download-card"
              onClick={() => setDownloadStarted(true)}
              className={cn(
                buttonVariants({ variant: "primary", size: "lg" }),
                "w-full font-semibold uppercase tracking-wider"
              )}
            >
              Download APK Now (v1.0.0 &bull; 7.0 MB)
            </ApkDownloadLink>
            {downloadStarted ? (
              <p
                role="status"
                className="flex items-center justify-center gap-1.5 rounded-xl border border-crimson-bright/40 bg-crimson/10 px-3 py-2 text-center text-xs text-white/90"
              >
                <CheckCircle2 className="h-3.5 w-3.5 shrink-0 text-crimson-bright" aria-hidden="true" />
                <span>
                  Download started &mdash; open{" "}
                  <span className="font-mono">{APK_FILENAME}</span> to install.
                </span>
              </p>
            ) : null}
            <a
              href={LINKS.githubReleases}
              target="_blank"
              rel="noopener noreferrer"
              className="block text-center text-xs font-medium uppercase tracking-wider text-white/65 transition-colors hover:text-crimson-bright"
            >
              View v1.0.0 Release Notes on GitHub &rarr;
            </a>
          </div>
        </div>

        {/* Indus Appstore (In Review) */}
        <div className="flex h-full flex-col justify-between rounded-2xl border border-white/12 bg-surface p-8">
          <div>
            <div className="flex items-center justify-between text-xs">
              <span className="rounded-full border border-white/20 bg-black/60 px-2.5 py-0.5 font-semibold uppercase tracking-wider text-white/75">
                In Review
              </span>
              <span className="font-mono text-white/50">Coming Soon</span>
            </div>

            <h3 className="mt-4 font-display text-3xl uppercase text-white">
              Indus Appstore
            </h3>
            <p className="mt-2 text-sm leading-relaxed text-white/70">
              Submitted for Indian store review. Coming soon on Indus Appstore
              with one-tap install and automatic store updates.
            </p>

            <ul className="mt-6 space-y-2.5 text-sm text-white/80">
              {[
                "Status: In Review for official store listing",
                "One-tap install & automatic updates once live",
                "Source & v1.0.0 changelog open on GitHub",
              ].map((line) => (
                <li key={line} className="flex items-center gap-2.5">
                  <Check className="h-4 w-4 shrink-0 text-white/60" aria-hidden="true" />
                  <span>{line}</span>
                </li>
              ))}
            </ul>
          </div>

          <div className="mt-8 space-y-3">
            <span
              aria-disabled="true"
              className={cn(
                buttonVariants({ variant: "glass", size: "lg" }),
                "h-auto min-h-12 w-full cursor-default whitespace-normal px-5 py-3 text-center text-xs leading-snug font-semibold uppercase tracking-wider opacity-75 hover:border-white/15 hover:bg-surface-elevated/80 sm:text-sm"
              )}
            >
              Coming Soon on Indus Appstore
            </span>
            <a
              href={LINKS.githubReleases}
              target="_blank"
              rel="noopener noreferrer"
              className="block text-center text-xs font-medium uppercase tracking-wider text-white/65 transition-colors hover:text-crimson-bright"
            >
              GitHub Release v1.0.0 &amp; Source &rarr;
            </a>
          </div>
        </div>
      </div>

      {/* Symmetrical Centered FAQ */}
      <div id="faq" className="mx-auto mt-24 max-w-3xl">
        <h2 className="mb-8 text-center font-display text-3xl uppercase tracking-tight text-white sm:text-4xl">
          Frequently Asked Questions
        </h2>

        <div className="grid grid-cols-1 gap-3">
          {FAQS.map((faq, idx) => (
            <AccordionItem
              key={faq.question}
              question={faq.question}
              answer={faq.answer}
              defaultOpen={idx === 0}
            />
          ))}
        </div>
      </div>
    </section>
  );
}
