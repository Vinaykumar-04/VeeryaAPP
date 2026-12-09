"use client";

import { Check, Download, Github, ShieldCheck, Smartphone } from "lucide-react";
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
      "Yes. Following our initial Indus Appstore and GitHub release, we plan to evaluate additional Android store distributions based on community feedback.",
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
      className="mx-auto max-w-6xl border-t border-white/10 px-4 py-20 sm:px-6"
    >
      {/* Download & Release Hub */}
      <div className="mb-12 max-w-2xl">
        <h2 className="font-serif text-3xl font-bold tracking-tight text-white sm:text-4xl">
          Two official ways to install v1.0.0.
        </h2>
        <p className="mt-3 text-base text-white/70">
          Choose one-tap updates via Indus Appstore or inspect the source and
          install the signed APK directly from GitHub.
        </p>
      </div>

      <div className="grid grid-cols-1 gap-6 md:grid-cols-2">
        {/* Indus Appstore Option */}
        <div className="flex flex-col justify-between rounded-2xl border border-crimson/40 bg-surface p-7">
          <div>
            <div className="flex items-center justify-between">
              <span className="inline-flex items-center gap-2 rounded-full bg-crimson/15 px-3 py-1 text-xs font-semibold text-crimson-bright">
                <Smartphone className="h-3.5 w-3.5" aria-hidden="true" />
                Recommended
              </span>
              <span className="font-mono text-xs text-white/55">
                Dec 15 · 11:48 AM IST
              </span>
            </div>

            <h3 className="mt-5 font-serif text-2xl font-bold text-white">
              Indus Appstore
            </h3>
            <p className="mt-2 text-sm leading-relaxed text-white/70">
              Official Indian Android store distribution with one-tap install,
              automatic release updates, and verified store listing.
            </p>

            <ul className="mt-6 space-y-2.5 text-sm text-white/80">
              {[
                "One-tap install & automatic version updates",
                "Verified production App Bundle (com.aistudio.veeryacharya.kvnrqt)",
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
              className={cn(buttonVariants({ variant: "primary", size: "lg" }), "w-full")}
            >
              <Download className="h-4 w-4" aria-hidden="true" />
              <span>Download APK (v1.0.0)</span>
            </a>
          </div>
        </div>

        {/* GitHub Releases Option */}
        <div className="flex flex-col justify-between rounded-2xl border border-white/14 bg-surface p-7">
          <div>
            <div className="flex items-center justify-between">
              <span className="inline-flex items-center gap-2 rounded-full border border-white/15 bg-surface-elevated px-3 py-1 text-xs font-semibold text-white/85">
                <Github className="h-3.5 w-3.5" aria-hidden="true" />
                Open Source
              </span>
              <span className="font-mono text-xs text-white/55">
                Direct APK &amp; Source
              </span>
            </div>

            <h3 className="mt-5 font-serif text-2xl font-bold text-white">
              GitHub Releases
            </h3>
            <p className="mt-2 text-sm leading-relaxed text-white/70">
              Inspect the Kotlin &amp; Jetpack Compose source code, review
              release changelogs, and download signed APKs directly.
            </p>

            <ul className="mt-6 space-y-2.5 text-sm text-white/80">
              {[
                "Full source visibility & release notes",
                "Direct signed APK download (VeeryaCharya-v1.0.0.apk)",
                "Star the repository & track upcoming milestones",
              ].map((line) => (
                <li key={line} className="flex items-center gap-2.5">
                  <ShieldCheck className="h-4 w-4 shrink-0 text-cyan" aria-hidden="true" />
                  <span>{line}</span>
                </li>
              ))}
            </ul>
          </div>

          <div className="mt-8 flex flex-col gap-2.5 sm:flex-row">
            <a
              href={LINKS.githubRepo}
              target="_blank"
              rel="noopener noreferrer"
              className={cn(buttonVariants({ variant: "glass", size: "lg" }), "flex-1")}
            >
              <Github className="h-4 w-4" aria-hidden="true" />
              <span>Star on GitHub</span>
            </a>
            <a
              href={LINKS.githubReleases}
              target="_blank"
              rel="noopener noreferrer"
              className={cn(buttonVariants({ variant: "ghost", size: "lg" }), "border border-white/10")}
            >
              <span>Releases</span>
            </a>
          </div>
        </div>
      </div>

      {/* FAQ Accordion */}
      <div id="faq" className="mt-20">
        <div className="mb-8 max-w-2xl">
          <h2 className="font-serif text-3xl font-bold tracking-tight text-white">
            Frequently Asked Questions
          </h2>
        </div>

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
