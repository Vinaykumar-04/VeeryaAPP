"use client";

import * as React from "react";
import Link from "next/link";
import {
  ArrowLeft,
  ArrowUpRight,
  CheckCircle2,
  Download,
  MessageSquare,
  Send,
  ShieldCheck,
} from "lucide-react";
import { APK_FILENAME, LINKS, withBasePath } from "@/lib/assets";
import { buttonVariants } from "@/components/ui/button";
import { cn } from "@/lib/utils";

const INSTALL_STEPS = [
  "Click Download APK Now below to save VeeryaCharya-v1.0.0.apk (7.04 MB).",
  "Open the downloaded file from your browser Downloads or notification shade.",
  "If Android prompts, allow \"Install unknown apps\" for your browser and tap Install.",
];

export function DownloadPageClient() {
  const [downloadStarted, setDownloadStarted] = React.useState(false);
  const [feedbackText, setFeedbackText] = React.useState("");
  const [feedbackSubmitted, setFeedbackSubmitted] = React.useState(false);

  function handleFeedbackSubmit(e: React.FormEvent) {
    e.preventDefault();
    const trimmed = feedbackText.trim();
    if (!trimmed) return;
    const subject = encodeURIComponent("Veerya Charya v1.0.0 Feedback");
    const body = encodeURIComponent(trimmed);
    window.location.href = `mailto:vinayvadla2580@gmail.com?subject=${subject}&body=${body}`;
    setFeedbackSubmitted(true);
  }

  return (
    <main className="bg-black text-white">
      <div className="mx-auto max-w-4xl px-5 py-14 sm:px-8 sm:py-20">
        <Link
          href="/"
          className="inline-flex items-center gap-2 text-xs font-semibold uppercase tracking-wider text-white/65 transition-colors hover:text-crimson-bright"
        >
          <ArrowLeft className="h-3.5 w-3.5" aria-hidden="true" />
          <span>Back to Home</span>
        </Link>

        {/* Thank You + Primary Download Card */}
        <section className="mt-8 rounded-3xl border border-crimson/45 bg-surface p-7 sm:p-11">
          <div className="flex flex-col items-start gap-6 sm:flex-row sm:items-center sm:justify-between">
            <div className="flex items-center gap-4">
              <img
                src={withBasePath("/assets/logo.png")}
                alt="Veerya Charya emblem"
                className="h-14 w-14 rounded-2xl object-contain"
              />
              <div>
                <p className="text-[11px] font-semibold uppercase tracking-[0.2em] text-crimson-bright tabular-nums">
                  THANK YOU &bull; v1.0.0 IS LIVE
                </p>
                <h1 className="mt-1 font-display text-3xl uppercase tracking-tight text-white sm:text-5xl">
                  THANK YOU FOR DOWNLOADING
                </h1>
              </div>
            </div>
          </div>

          <p className="mt-5 max-w-2xl text-sm leading-relaxed text-white/75 sm:text-base">
            Thank you for choosing{" "}
            <strong className="text-white">Veerya Charya</strong>. Your signed{" "}
            <span className="font-mono text-white/90">{APK_FILENAME}</span>{" "}
            build is ready below—no ads, local-first storage, and every core
            module unlocked out of the box.
          </p>

          <div className="mt-8 flex flex-col items-stretch gap-3 sm:flex-row sm:items-center">
            <a
              href={LINKS.directApk}
              download={APK_FILENAME}
              onClick={() => setDownloadStarted(true)}
              className={cn(
                buttonVariants({ variant: "primary", size: "lg" }),
                "h-12 gap-2.5 px-8 text-xs font-semibold uppercase tracking-wider tabular-nums sm:w-auto"
              )}
            >
              <Download className="h-4 w-4" aria-hidden="true" />
              <span>Download APK Now (v1.0.0 &bull; 7.0 MB)</span>
            </a>

            <a
              href={LINKS.githubReleases}
              target="_blank"
              rel="noopener noreferrer"
              className={cn(
                buttonVariants({ variant: "glass", size: "lg" }),
                "h-12 gap-1.5 px-6 text-xs font-semibold uppercase tracking-wider sm:w-auto"
              )}
            >
              <span>Release Notes</span>
              <ArrowUpRight className="h-3.5 w-3.5" aria-hidden="true" />
            </a>
          </div>

          {downloadStarted ? (
            <p
              role="status"
              className="mt-4 inline-flex items-center gap-2 rounded-full border border-crimson-bright/45 bg-crimson/15 px-4 py-1.5 text-xs font-medium text-white"
            >
              <CheckCircle2
                className="h-4 w-4 shrink-0 text-crimson-bright"
                aria-hidden="true"
              />
              <span>
                Downloading <span className="font-mono">{APK_FILENAME}</span>{" "}
                (7.04 MB) &mdash; check your browser Downloads to install.
              </span>
            </p>
          ) : null}

          <div className="mt-8 border-t border-white/12 pt-6">
            <p className="mb-3 flex items-center gap-2 text-xs font-semibold uppercase tracking-wider text-white/80">
              <ShieldCheck className="h-4 w-4 text-crimson-bright" aria-hidden="true" />
              <span>Quick Android Install Steps</span>
            </p>
            <ol className="grid grid-cols-1 gap-3 text-xs leading-relaxed text-white/70 sm:grid-cols-3">
              {INSTALL_STEPS.map((step, idx) => (
                <li
                  key={step}
                  className="rounded-xl border border-white/10 bg-black/60 p-4"
                >
                  <span className="font-mono text-[11px] font-bold text-crimson-bright">
                    0{idx + 1}
                  </span>
                  <p className="mt-1.5">{step}</p>
                </li>
              ))}
            </ol>
          </div>
        </section>

        {/* Feedback Note Section */}
        <section className="mt-8 rounded-3xl border border-white/12 bg-surface p-7 sm:p-10">
          <div className="flex items-start gap-3">
            <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-xl border border-crimson/40 bg-crimson/15 text-crimson-bright">
              <MessageSquare className="h-5 w-5" aria-hidden="true" />
            </div>
            <div>
              <p className="text-[11px] font-semibold uppercase tracking-[0.2em] text-crimson-bright">
                A NOTE FROM THE BUILDER
              </p>
              <h2 className="mt-1 font-display text-2xl uppercase tracking-tight text-white sm:text-3xl">
                SHARE YOUR v1.0.0 FEEDBACK
              </h2>
            </div>
          </div>

          <p className="mt-4 text-sm leading-relaxed text-white/75">
            Veerya Charya is independently built and actively evolving toward{" "}
            <strong className="text-white">v1.1</strong>. If you run into a
            layout quirk, want a specific training or macro feature, or found
            all five hidden seals, leave a note below—every message goes
            straight to{" "}
            <a
              href={LINKS.supportEmail}
              className="text-white underline underline-offset-2 hover:text-crimson-bright"
            >
              vinayvadla2580@gmail.com
            </a>
            .
          </p>

          <form onSubmit={handleFeedbackSubmit} className="mt-6 space-y-4">
            <div>
              <label
                htmlFor="veerya-feedback-note"
                className="mb-2 block text-xs font-semibold uppercase tracking-wider text-white/70"
              >
                Your Feedback Note
              </label>
              <textarea
                id="veerya-feedback-note"
                rows={4}
                value={feedbackText}
                onChange={(e) => {
                  setFeedbackText(e.target.value);
                  if (feedbackSubmitted) setFeedbackSubmitted(false);
                }}
                placeholder="Tell us what you loved, what device you're on, or what feature you want in v1.1..."
                className="w-full rounded-2xl border border-white/15 bg-black px-4 py-3 text-sm text-white placeholder:text-white/40 focus:border-crimson-bright focus:outline-none"
              />
            </div>

            <div className="flex flex-wrap items-center gap-3">
              <button
                type="submit"
                disabled={!feedbackText.trim()}
                className={cn(
                  buttonVariants({ variant: "primary", size: "md" }),
                  "gap-2 px-6 text-xs font-semibold uppercase tracking-wider disabled:cursor-not-allowed disabled:opacity-50"
                )}
              >
                <Send className="h-3.5 w-3.5" aria-hidden="true" />
                <span>Send Feedback Note</span>
              </button>

              <a
                href={`${LINKS.githubRepo}/issues`}
                target="_blank"
                rel="noopener noreferrer"
                className={cn(
                  buttonVariants({ variant: "glass", size: "md" }),
                  "gap-1.5 px-5 text-xs font-semibold uppercase tracking-wider"
                )}
              >
                <span>Open GitHub Issue</span>
                <ArrowUpRight className="h-3.5 w-3.5" aria-hidden="true" />
              </a>
            </div>

            {feedbackSubmitted ? (
              <p role="status" className="text-xs font-medium text-crimson-bright">
                Opening your email client with your feedback note ready to send.
              </p>
            ) : null}
          </form>
        </section>
      </div>
    </main>
  );
}
