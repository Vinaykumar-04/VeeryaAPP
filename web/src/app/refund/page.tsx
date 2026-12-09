import type { Metadata } from "next";
import Link from "next/link";

export const metadata: Metadata = {
  title: "Refund & Cancellation Policy — Veerya Charya",
  description:
    "Refund and cancellation terms for Veerya Charya Pro subscriptions.",
};

export default function RefundPolicyPage() {
  return (
    <main className="mx-auto max-w-3xl px-4 py-16 sm:px-6 sm:py-20">
      <h1 className="font-serif text-3xl font-bold tracking-tight text-white sm:text-4xl">
        Refund &amp; Cancellation Policy
      </h1>
      <p className="mt-3 text-sm text-white/60">
        Effective Date: December 2026 &middot; Legal Entity:{" "}
        <strong className="text-white">[Legal Business Name]</strong>
      </p>

      <div className="mt-10 space-y-8 text-sm leading-relaxed text-white/75">
        <section className="space-y-3">
          <h2 className="font-serif text-xl font-semibold text-white">
            1. What This Policy Covers
          </h2>
          <p>
            This policy applies to digital <strong>Veerya Pro</strong>{" "}
            trials and subscriptions purchased inside the Veerya Charya Android
            app via <strong>Razorpay</strong>.
          </p>
        </section>

        <section className="space-y-3">
          <h2 className="font-serif text-xl font-semibold text-white">
            2. Cancellation Terms
          </h2>
          <div className="rounded-2xl border border-white/12 bg-surface p-5">
            <p className="text-white/85">
              <strong>[Cancellation Terms Placeholder]:</strong> [Insert your
              exact cancellation rules here — e.g., users can cancel renewal
              anytime before the next billing date inside the app or by
              emailing support, and access continues until the end of the paid
              period.]
            </p>
          </div>
        </section>

        <section className="space-y-3">
          <h2 className="font-serif text-xl font-semibold text-white">
            3. Refund Terms &amp; Timelines
          </h2>
          <div className="rounded-2xl border border-white/12 bg-surface p-5">
            <p className="text-white/85">
              <strong>[Refund Terms Placeholder]:</strong> [Insert your exact
              refund eligibility window and rules here — e.g., whether
              subscriptions are refundable within X days of purchase, handling
              of duplicate/failed charges, and Razorpay refund processing time
              of 5–7 business days to the original payment method.]
            </p>
          </div>
        </section>

        <section className="space-y-3">
          <h2 className="font-serif text-xl font-semibold text-white">
            4. How to Request a Cancellation or Refund
          </h2>
          <p>
            Email{" "}
            <a
              href="mailto:vinayvadla2580@gmail.com"
              className="text-white underline underline-offset-2"
            >
              vinayvadla2580@gmail.com
            </a>{" "}
            or call <strong>[Support Phone Number]</strong> with your account
            email/phone and Razorpay payment ID, or reach out via our{" "}
            <Link href="/contact" className="text-white underline underline-offset-2">
              Contact Page
            </Link>
            .
          </p>
        </section>
      </div>
    </main>
  );
}
