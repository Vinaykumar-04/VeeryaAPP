import type { Metadata } from "next";
import Link from "next/link";
import { Check } from "lucide-react";
import { APK_FILENAME, LINKS } from "@/lib/assets";
import { buttonVariants } from "@/components/ui/button";
import { cn } from "@/lib/utils";

export const metadata: Metadata = {
  title: "Pricing — Veerya Charya",
  description:
    "Transparent pricing for Veerya Charya Free and Veerya Pro (₹10 7-Day Trial, ₹79/month, ₹999/annual, ₹1,199 Lifetime).",
};

const PRO_PLANS = [
  { name: "7-Day Pro Trial", price: "₹10", note: "One-time pass" },
  { name: "Monthly", price: "₹79", note: "per month" },
  { name: "Annual", price: "₹999", note: "per year" },
  { name: "Lifetime", price: "₹1,199", note: "One-time unlock" },
];

export default function PricingPage() {
  return (
    <main className="mx-auto max-w-5xl px-4 py-16 sm:px-6 sm:py-20">
      <div className="mx-auto max-w-2xl text-center">
        <h1 className="font-display text-4xl uppercase tracking-tight text-white sm:text-5xl">
          SIMPLE, TRANSPARENT PRICING
        </h1>
        <p className="mt-3 text-base text-white/70">
          Start free with core daily tracking. Upgrade to Veerya Pro inside the
          Android app via Razorpay with no hidden fees.
        </p>
      </div>

      <div className="mt-12 grid grid-cols-1 gap-6 md:grid-cols-2">
        {/* Free Tier */}
        <div className="flex flex-col justify-between rounded-2xl border border-white/15 bg-surface p-8">
          <div>
            <p className="text-xs font-semibold uppercase tracking-wider text-white/60">
              Core Plan
            </p>
            <h2 className="mt-3 font-display text-3xl uppercase text-white">
              Veerya Free
            </h2>
            <p className="mt-4 font-mono text-3xl font-bold text-white">
              &#8377;0
            </p>
            <p className="mt-1 text-xs text-white/55">
              Free forever &middot; No payment required
            </p>

            <ul className="mt-6 space-y-2.5 text-sm text-white/80">
              {[
                "Charya habit & streak tracking",
                "Fuel Katch-McArdle calorie & macro logging",
                "Train workouts & daily step goals",
                "Wellness check-ins & local-first storage",
              ].map((item) => (
                <li key={item} className="flex items-center gap-2.5">
                  <Check className="h-4 w-4 shrink-0 text-crimson-bright" aria-hidden="true" />
                  <span>{item}</span>
                </li>
              ))}
            </ul>
          </div>

          <div className="mt-8">
            <a
              href={LINKS.directApk}
              download={APK_FILENAME}
              className={cn(
                buttonVariants({ variant: "glass", size: "lg" }),
                "w-full font-semibold uppercase tracking-wider"
              )}
            >
              Download APK Now (v1.0.0 &bull; 7 MB)
            </a>
          </div>
        </div>

        {/* Veerya Pro Tier */}
        <div className="flex flex-col justify-between rounded-2xl border border-crimson-bright/50 bg-surface p-8">
          <div>
            <p className="text-xs font-semibold uppercase tracking-wider text-crimson-bright">
              In-App Upgrade
            </p>
            <h2 className="mt-3 font-display text-3xl uppercase text-white">
              Veerya Pro
            </h2>
            <p className="mt-1 text-xs text-white/65">
              Final prices with no hidden charges &middot; Purchased inside the
              app via Razorpay
            </p>

            <div className="mt-5 grid grid-cols-2 gap-2.5">
              {PRO_PLANS.map((plan) => (
                <div
                  key={plan.name}
                  className="rounded-xl border border-white/12 bg-black p-3"
                >
                  <p className="text-[11px] font-semibold uppercase tracking-wider text-white/65">
                    {plan.name}
                  </p>
                  <p className="mt-1 font-mono text-xl font-bold text-white">
                    {plan.price}
                  </p>
                  <p className="mt-0.5 text-[11px] text-crimson-bright">
                    {plan.note}
                  </p>
                </div>
              ))}
            </div>

            <ul className="mt-6 space-y-2.5 text-sm text-white/80">
              {[
                "Everything in Veerya Free",
                "Aacharya AI coaching & guidance",
                "Cloud Firestore sync across sessions",
                "Expanded Insights & Tapasya Gold themes",
              ].map((item) => (
                <li key={item} className="flex items-center gap-2.5">
                  <Check className="h-4 w-4 shrink-0 text-crimson-bright" aria-hidden="true" />
                  <span>{item}</span>
                </li>
              ))}
            </ul>
          </div>

          <div className="mt-8 space-y-2.5">
            <a
              href={LINKS.directApk}
              download={APK_FILENAME}
              className={cn(
                buttonVariants({ variant: "primary", size: "lg" }),
                "w-full font-semibold uppercase tracking-wider"
              )}
            >
              Download v1.0.0 &mdash; Out Now
            </a>
            <p className="text-center text-[11px] text-white/55">
              Payments processed inside the app via Razorpay (UPI, Cards,
              Netbanking). See{" "}
              <Link href="/refund" className="underline underline-offset-2 hover:text-white">
                Refund &amp; Cancellation Policy
              </Link>
              .
            </p>
          </div>
        </div>
      </div>
    </main>
  );
}
