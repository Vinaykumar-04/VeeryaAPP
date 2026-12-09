import type { Metadata } from "next";
import Link from "next/link";

export const metadata: Metadata = {
  title: "Terms & Conditions — Veerya Charya",
  description: "Terms and Conditions for using Veerya Charya and its website.",
};

export default function TermsPage() {
  return (
    <main className="mx-auto max-w-3xl px-4 py-16 sm:px-6 sm:py-20">
      <h1 className="font-serif text-3xl font-bold tracking-tight text-white sm:text-4xl">
        Terms &amp; Conditions
      </h1>
      <p className="mt-3 text-sm text-white/60">
        Effective Date: December 2026 &middot; Operated by{" "}
        <strong className="text-white">Vinay Kumar V</strong>
      </p>

      <div className="mt-10 space-y-8 text-sm leading-relaxed text-white/75">
        <section className="space-y-3">
          <h2 className="font-serif text-xl font-semibold text-white">
            1. Acceptance of Terms
          </h2>
          <p>
            By downloading or using <strong>Veerya Charya</strong> or browsing
            this website, you agree to these Terms &amp; Conditions. Veerya
            Charya is operated by <strong className="text-white">Vinay Kumar V</strong>,
            located in <strong className="text-white">Hyderabad, Telangana, India</strong>.
          </p>
        </section>

        <section className="space-y-3">
          <h2 className="font-serif text-xl font-semibold text-white">
            2. App Purpose &amp; Health Disclaimer
          </h2>
          <p>
            Veerya Charya provides personal habit, workout, macro/calorie
            calculation, and wellness logging tools for general informational
            and self-tracking purposes only. It is not medical advice. Consult a
            qualified healthcare professional before starting any diet or
            exercise program.
          </p>
        </section>

        <section className="space-y-3">
          <h2 className="font-serif text-xl font-semibold text-white">
            3. Accounts &amp; Acceptable Use
          </h2>
          <p>
            You are responsible for keeping your login credentials secure and
            for all activity under your account. You agree not to misuse,
            reverse-engineer for unlawful purposes, or disrupt the app or
            cloud services.
          </p>
        </section>

        <section className="space-y-3">
          <h2 className="font-serif text-xl font-semibold text-white">
            4. Veerya Pro &amp; Payments
          </h2>
          <p>
            Core features are free. Optional <strong>Veerya Pro</strong>{" "}
            subscriptions and trials are billed at the prices shown on our{" "}
            <Link href="/pricing" className="text-white underline underline-offset-2">
              Pricing
            </Link>{" "}
            page and processed securely through <strong>Razorpay</strong>.
            Refunds and cancellations are governed by our{" "}
            <Link href="/refund" className="text-white underline underline-offset-2">
              Refund &amp; Cancellation Policy
            </Link>
            .
          </p>
        </section>

        <section className="space-y-3">
          <h2 className="font-serif text-xl font-semibold text-white">
            5. Limitation of Liability
          </h2>
          <p>
            To the fullest extent permitted by Indian law,{" "}
            <strong className="text-white">Vinay Kumar V</strong> is not liable for indirect,
            incidental, or consequential damages arising from your use of the
            app or website.
          </p>
        </section>

        <section className="space-y-3">
          <h2 className="font-serif text-xl font-semibold text-white">
            6. Governing Law &amp; Jurisdiction
          </h2>
          <p>
            These Terms are governed by the laws of India. Any disputes shall be
            subject to the courts in <strong className="text-white">Hyderabad, Telangana, India</strong>.
          </p>
        </section>
      </div>
    </main>
  );
}
