import type { Metadata } from "next";
import Link from "next/link";
import { LINKS } from "@/lib/assets";

export const metadata: Metadata = {
  title: "About Us — Veerya Charya",
  description:
    "About Veerya Charya, an Android habit, streak, workout, macro, and wellness app.",
};

export default function AboutPage() {
  return (
    <main className="mx-auto max-w-3xl px-4 py-16 sm:px-6 sm:py-20">
      <h1 className="font-serif text-3xl font-bold tracking-tight text-white sm:text-4xl">
        About Veerya Charya
      </h1>
      <p className="mt-4 text-base leading-relaxed text-white/75">
        <strong>Veerya Charya</strong> (package{" "}
        <code className="rounded bg-surface px-1.5 py-0.5 font-mono text-xs text-white/85">
          com.aistudio.veeryacharya.kvnrqt
        </code>
        ) is an Android personal discipline and fitness companion built by{" "}
        <strong>[Legal Business Name]</strong>.
      </p>

      <div className="mt-10 space-y-8 text-sm leading-relaxed text-white/75">
        <section className="space-y-3">
          <h2 className="font-serif text-xl font-semibold text-white">
            What We Build
          </h2>
          <p>
            Built natively in Kotlin and Jetpack Compose, Veerya Charya brings
            daily rituals &amp; streaks (<strong>Charya</strong>), Katch-McArdle
            macro and calorie tracking (<strong>Fuel</strong>), strength and
            bodyweight workout logging (<strong>Train</strong>), and sleep,
            hydration, and mood check-ins (<strong>Wellness</strong>) into one
            focused mobile workspace.
          </p>
        </section>

        <section className="space-y-3">
          <h2 className="font-serif text-xl font-semibold text-white">
            Where We Are Available
          </h2>
          <p>
            Veerya Charya v1.0.0 is launching exclusively on{" "}
            <strong>Indus Appstore</strong> (December 15, 2026 at 11:48 AM IST)
            and{" "}
            <a
              href={LINKS.githubRepo}
              target="_blank"
              rel="noopener noreferrer"
              className="text-white underline underline-offset-2"
            >
              GitHub
            </a>
            .
          </p>
        </section>

        <section className="rounded-2xl border border-white/12 bg-surface p-6 space-y-2">
          <h2 className="font-serif text-xl font-semibold text-white">
            Business Details
          </h2>
          <p>
            <strong className="text-white">Legal Business Name:</strong> [Legal
            Business Name]
          </p>
          <p>
            <strong className="text-white">Registered Address:</strong> [Full
            Business Address]
          </p>
          <p>
            <strong className="text-white">Support:</strong>{" "}
            <a
              href="mailto:vinayvadla2580@gmail.com"
              className="text-white underline underline-offset-2"
            >
              vinayvadla2580@gmail.com
            </a>{" "}
            &middot; [Support Phone Number]
          </p>
          <p className="pt-2">
            <Link href="/contact" className="text-white underline underline-offset-2">
              Contact us or reach our Grievance Officer &rarr;
            </Link>
          </p>
        </section>
      </div>
    </main>
  );
}
