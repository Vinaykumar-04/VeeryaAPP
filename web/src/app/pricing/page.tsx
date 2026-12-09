import type { Metadata } from "next";
import Link from "next/link";
import { Check } from "lucide-react";
import { buttonVariants } from "@/components/ui/button";
import { cn } from "@/lib/utils";

export const metadata: Metadata = {
  title: "Pricing — Veerya Charya",
  description:
    "Transparent pricing for Veerya Charya Free and Veerya Pro subscriptions.",
};

export default function PricingPage() {
  return (
    <main className="mx-auto max-w-5xl px-4 py-16 sm:px-6 sm:py-20">
      <div className="mx-auto max-w-2xl text-center">
        <h1 className="font-serif text-3xl font-bold tracking-tight text-white sm:text-4xl">
          Simple, Transparent Pricing
        </h1>
        <p className="mt-3 text-base text-white/70">
          Start free with core daily tracking. Upgrade to Veerya Pro inside the
          app via Razorpay with no hidden fees.
        </p>
      </div>

      <div className="mt-12 grid grid-cols-1 gap-6 md:grid-cols-2">
        {/* Free Tier */}
        <div className="flex flex-col justify-between rounded-2xl border border-white/12 bg-surface p-8">
          <div>
            <p className="text-xs font-semibold uppercase tracking-wider text-white/60">
              Core Plan
            </p>
            <h2 className="mt-3 font-serif text-2xl font-bold text-white">
              Veerya Free
            </h2>
            <p className="mt-4 font-mono text-3xl font-bold text-white">
              &#8377;0
            </p>
            <p className="mt-1 text-xs text-white/55">
              Free forever · No credit card required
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
            <Link
              href="/#download"
              className={cn(
                buttonVariants({ variant: "glass", size: "lg" }),
                "w-full font-medium"
              )}
            >
              Download Free App
            </Link>
          </div>
        </div>

        {/* Veerya Pro Tier */}
        <div className="flex flex-col justify-between rounded-2xl border border-gold/45 bg-surface p-8">
          <div>
            <p className="text-xs font-semibold uppercase tracking-wider text-gold">
              Optional Upgrade
            </p>
            <h2 className="mt-3 font-serif text-2xl font-bold text-white">
              Veerya Pro
            </h2>
            <p className="mt-4 font-mono text-2xl font-bold text-white">
              [Pro Price — e.g. &#8377;X / month or &#8377;Y / year]
            </p>
            <p className="mt-1 text-xs text-white/65">
              [Tax / GST details — e.g. Inclusive of 18% GST] &middot; [Trial
              duration, if any]
            </p>

            <ul className="mt-6 space-y-2.5 text-sm text-white/80">
              {[
                "Everything in Veerya Free",
                "Aacharya AI coaching & guidance",
                "Cloud Firestore sync across sessions",
                "Expanded Insights & Tapasya Gold themes",
              ].map((item) => (
                <li key={item} className="flex items-center gap-2.5">
                  <Check className="h-4 w-4 shrink-0 text-gold" aria-hidden="true" />
                  <span>{item}</span>
                </li>
              ))}
            </ul>
          </div>

          <div className="mt-8 space-y-2">
            <Link
              href="/#download"
              className={cn(
                buttonVariants({ variant: "gold", size: "lg" }),
                "w-full font-medium"
              )}
            >
              Upgrade Inside App (Razorpay)
            </Link>
            <p className="text-center text-[11px] text-white/55">
              Payments processed via Razorpay (UPI, Cards, Netbanking). See{" "}
              <Link href="/refund" className="underline underline-offset-2">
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
