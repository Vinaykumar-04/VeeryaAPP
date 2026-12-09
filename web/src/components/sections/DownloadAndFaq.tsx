"use client";

import { Check } from "lucide-react";
import { LINKS } from "@/lib/assets";
import { buttonVariants } from "@/components/ui/button";
import { AccordionItem } from "@/components/ui/accordion";
import { cn } from "@/lib/utils";

const FAQS = [
  {
    question: "Where can I download Veerya Charya right now?",
    answer:
      "Veerya Charya v1.0.0 is launching exclusively on Indus Appstore (December 15, 2026 at 11:48 AM IST) and via GitHub Releases (direct signed APK). Google Play and Apple App Store are not available yet.",
  },
  {
    question: "Will Veerya Charya expand to other app stores later?",
    answer:
      "Yes. Following our initial Indus Appstore and GitHub release, we plan to evaluate additional store distributions based on community feedback.",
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
  return (
    <section
      id="download"
      className="mx-auto max-w-6xl border-t border-white/10 px-5 py-20 sm:px-8 sm:py-24"
    >
      <div className="mx-auto mb-14 max-w-2xl text-center">
        <h2 className="font-display text-4xl uppercase tracking-tight text-white sm:text-5xl">
          TWO OFFICIAL RELEASES
        </h2>
        <p className="mt-3 text-sm text-white/65">
          Available exclusively on Indus Appstore and GitHub.
        </p>
      </div>

      <div className="grid grid-cols-1 gap-6 md:grid-cols-2">
        {/* Indus Appstore */}
        <div className="flex flex-col justify-between rounded-2xl border border-crimson/50 bg-surface p-8">
          <div>
            <div className="flex items-center justify-between text-xs">
              <span className="font-semibold uppercase tracking-wider text-crimson-bright">
                Recommended
              </span>
              <span className="font-mono text-white/50">Dec 15 · 11:48 IST</span>
            </div>

            <h3 className="mt-4 font-display text-3xl uppercase text-white">
              Indus Appstore
            </h3>
            <p className="mt-2 text-sm leading-relaxed text-white/70">
              Official Indian Android store distribution with one-tap install
              and automatic updates.
            </p>

            <ul className="mt-6 space-y-2.5 text-sm text-white/80">
              {[
                "One-tap install & automatic updates",
                "Verified production App Bundle",
                "Supports Android 8.0+ devices",
              ].map((line) => (
                <li key={line} className="flex items-center gap-2.5">
                  <Check className="h-4 w-4 shrink-0 text-crimson-bright" aria-hidden="true" />
                  <span>{line}</span>
                </li>
              ))}
            </ul>
          </div>

          <div className="mt-8">
            <a
              href={LINKS.directApk}
              download
              className={cn(
                buttonVariants({ variant: "primary", size: "lg" }),
                "w-full font-semibold uppercase tracking-wider"
              )}
            >
              Download APK (v1.0.0)
            </a>
          </div>
        </div>

        {/* GitHub Releases */}
        <div className="flex flex-col justify-between rounded-2xl border border-white/15 bg-surface p-8">
          <div>
            <div className="flex items-center justify-between text-xs">
              <span className="font-semibold uppercase tracking-wider text-white/70">
                Open Source
              </span>
              <span className="font-mono text-white/50">Source &amp; APK</span>
            </div>

            <h3 className="mt-4 font-display text-3xl uppercase text-white">
              GitHub Releases
            </h3>
            <p className="mt-2 text-sm leading-relaxed text-white/70">
              Inspect the Kotlin &amp; Jetpack Compose source code, read
              changelogs, and download signed APKs directly.
            </p>

            <ul className="mt-6 space-y-2.5 text-sm text-white/80">
              {[
                "Full source visibility & release notes",
                "Direct signed APK download",
                "Star the repo & follow milestones",
              ].map((line) => (
                <li key={line} className="flex items-center gap-2.5">
                  <Check className="h-4 w-4 shrink-0 text-white/60" aria-hidden="true" />
                  <span>{line}</span>
                </li>
              ))}
            </ul>
          </div>

          <div className="mt-8">
            <a
              href={LINKS.githubRepo}
              target="_blank"
              rel="noopener noreferrer"
              className={cn(
                buttonVariants({ variant: "glass", size: "lg" }),
                "w-full font-semibold uppercase tracking-wider"
              )}
            >
              View on GitHub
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
