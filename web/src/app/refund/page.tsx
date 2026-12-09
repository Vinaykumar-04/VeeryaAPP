import type { Metadata } from "next";
import Link from "next/link";

export const metadata: Metadata = {
  title: "Refund & Cancellation Policy — Veerya Charya",
  description:
    "Refund and cancellation terms for Veerya Charya Pro subscriptions and trials.",
};

export default function RefundPolicyPage() {
  return (
    <main className="mx-auto max-w-3xl px-4 py-16 sm:px-6 sm:py-20">
      <h1 className="font-display text-4xl uppercase tracking-tight text-white sm:text-5xl">
        Refund &amp; Cancellation Policy
      </h1>
      <p className="mt-3 text-sm text-white/60">
        Effective Date: December 2026 &middot; Legal Entity:{" "}
        <strong className="text-white">Vinay Kumar V</strong>
      </p>

      <div className="mt-10 space-y-8 text-sm leading-relaxed text-white/75">
        <section className="space-y-3">
          <h2 className="font-display text-2xl uppercase text-white">
            1. Scope
          </h2>
          <p>
            This policy applies to digital <strong>Veerya Pro</strong>{" "}
            subscriptions (Monthly &#8377;79, Annual &#8377;499), Lifetime
            unlocks (&#8377;1,199), and the 7-Day Pro Trial (&#8377;10)
            purchased inside the Veerya Charya Android app via{" "}
            <strong>Razorpay</strong>.
          </p>
        </section>

        <section className="space-y-3">
          <h2 className="font-display text-2xl uppercase text-white">
            2. Cancellation Terms
          </h2>
          <p>
            You may cancel your recurring Veerya Pro subscription anytime
            before the next billing date. After cancellation, you will not be
            charged again, and your Pro access remains active until the end of
            the current paid billing period.
          </p>
        </section>

        <section className="space-y-3">
          <h2 className="font-display text-2xl uppercase text-white">
            3. Refund Terms &amp; Timelines
          </h2>
          <ul className="list-disc space-y-2 pl-5">
            <li>
              Digital subscriptions, Lifetime unlocks, and &#8377;10 7-Day Pro
              trials are non-refundable once activated on your account.
            </li>
            <li>
              If you experience a duplicate payment or a failed Razorpay
              transaction where funds were debited, the amount is refunded to
              your original payment method within{" "}
              <strong className="text-white">5&ndash;7 business days</strong>{" "}
              after verification.
            </li>
          </ul>
        </section>

        <section className="space-y-3">
          <h2 className="font-display text-2xl uppercase text-white">
            4. How to Request Help
          </h2>
          <p>
            Email{" "}
            <a
              href="mailto:vinayvadla2580@gmail.com"
              className="text-white underline underline-offset-2"
            >
              vinayvadla2580@gmail.com
            </a>{" "}
            with your account email/phone and Razorpay payment ID, or reach out
            via our{" "}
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
