import type { Metadata } from "next";
import Link from "next/link";

export const metadata: Metadata = {
  title: "Privacy Policy — Veerya Charya",
  description:
    "Privacy Policy for Veerya Charya (com.aistudio.veeryacharya.kvnrqt) under Indian data protection standards.",
};

export default function PrivacyPolicyPage() {
  return (
    <main className="mx-auto max-w-3xl px-4 py-16 sm:px-6 sm:py-20">
      <h1 className="font-serif text-3xl font-bold tracking-tight text-white sm:text-4xl">
        Privacy Policy
      </h1>
      <p className="mt-3 text-sm text-white/60">
        Effective Date: December 2026 &middot; App:{" "}
        <strong className="text-white">Veerya Charya</strong> (
        <code className="rounded bg-surface px-1.5 py-0.5 font-mono text-xs text-white/85">
          com.aistudio.veeryacharya.kvnrqt
        </code>
        ) &middot; Legal Entity: <strong className="text-white">[Legal Business Name]</strong>
      </p>

      <div className="mt-10 space-y-8 text-sm leading-relaxed text-white/75">
        <section className="space-y-3">
          <h2 className="font-serif text-xl font-semibold text-white">
            1. Who We Are
          </h2>
          <p>
            This Privacy Policy explains how <strong>[Legal Business Name]</strong>{" "}
            (&ldquo;we&rdquo;, &ldquo;us&rdquo;, &ldquo;our&rdquo;), located at{" "}
            <strong>[Full Business Address]</strong>, collects, uses, stores,
            and protects your personal data when you use the{" "}
            <strong>Veerya Charya</strong> Android app and this website.
          </p>
        </section>

        <section className="space-y-3">
          <h2 className="font-serif text-xl font-semibold text-white">
            2. What Data We Collect &amp; Why
          </h2>
          <p>
            In line with the Digital Personal Data Protection Act, 2023 (DPDP
            Act), we collect only the data strictly needed for each feature:
          </p>
          <ul className="list-disc space-y-2 pl-5">
            <li>
              <strong className="text-white">Account Information:</strong> Email
              address, phone number (for OTP login), display name, and user ID
              to authenticate your account and sync your profile.
            </li>
            <li>
              <strong className="text-white">Habit &amp; Streak Logs:</strong>{" "}
              Habits, completion statuses, streak counts, and timestamps to run
              the Charya tracker.
            </li>
            <li>
              <strong className="text-white">Food &amp; Nutrition Entries:</strong>{" "}
              Meal logs, calorie targets, and macro entries (protein, carbs,
              fats) to run the Fuel tracker.
            </li>
            <li>
              <strong className="text-white">App Diagnostics:</strong> App
              version, device model, Android OS version, and crash logs to fix
              bugs and keep the app stable.
            </li>
            <li>
              <strong className="text-white">Website Contact Form:</strong> Name,
              email address, and your message — used solely to reply to your
              support or grievance inquiry.
            </li>
          </ul>
        </section>

        <section className="space-y-3">
          <h2 className="font-serif text-xl font-semibold text-white">
            3. Who We Share Data With (Third-Party Services)
          </h2>
          <p>
            We do not sell your personal data. We share data only with trusted
            service providers needed to operate the app:
          </p>
          <ul className="list-disc space-y-2 pl-5">
            <li>
              <strong className="text-white">
                Firebase Authentication (Google):
              </strong>{" "}
              Handles Google Sign-In and Phone OTP verification.
            </li>
            <li>
              <strong className="text-white">Cloud Firestore (Google):</strong>{" "}
              Stores and syncs your app data over encrypted HTTPS/TLS
              connections.
            </li>
            <li>
              <strong className="text-white">Razorpay:</strong> Processes Veerya
              Pro trial and subscription payments. Card, UPI, and banking
              details are handled directly on Razorpay&rsquo;s PCI-DSS compliant
              checkout and are never stored on our servers.
            </li>
          </ul>
        </section>

        <section className="space-y-3">
          <h2 className="font-serif text-xl font-semibold text-white">
            4. Cookies &amp; Website Trackers
          </h2>
          <p>
            This website currently uses <strong>zero</strong> third-party
            analytics tools, advertising pixels, chat widgets, or tracking
            cookies. We use only one essential browser{" "}
            <code className="rounded bg-surface px-1.5 py-0.5 font-mono text-xs text-white/85">
              localStorage
            </code>{" "}
            key (
            <code className="rounded bg-surface px-1.5 py-0.5 font-mono text-xs text-white/85">
              veerya_cookie_consent
            </code>
            ) to remember your Accept or Reject choice on the cookie banner.
          </p>
        </section>

        <section className="space-y-3">
          <h2 className="font-serif text-xl font-semibold text-white">
            5. How Long We Keep Your Data
          </h2>
          <p>
            We keep your account, habit, and nutrition data for as long as your
            account stays active, or until you ask us to delete it. Contact form
            inquiries are kept only as long as needed to resolve your request
            and comply with legal record-keeping rules.
          </p>
        </section>

        <section className="space-y-3">
          <h2 className="font-serif text-xl font-semibold text-white">
            6. Your Rights (Access, Correction &amp; Deletion)
          </h2>
          <p>
            Under the DPDP Act 2023, you have the right to ask for a summary of
            your personal data, request corrections to inaccurate data, withdraw
            consent, or request permanent deletion of your account and cloud
            data.
          </p>
          <div className="rounded-2xl border border-white/12 bg-surface p-5">
            <p className="text-white/85">
              To access, correct, or delete your data, email{" "}
              <a
                href="mailto:vinayvadla2580@gmail.com"
                className="text-white underline underline-offset-2"
              >
                vinayvadla2580@gmail.com
              </a>{" "}
              or contact our Grievance Officer below. Verified requests are
              processed within <strong>7 business days</strong>.
            </p>
          </div>
        </section>

        <section className="space-y-3">
          <h2 className="font-serif text-xl font-semibold text-white">
            7. Grievance Officer (IT Rules &amp; DPDP Act)
          </h2>
          <div className="rounded-2xl border border-white/12 bg-surface p-5 space-y-1">
            <p>
              <strong className="text-white">Name:</strong> [Grievance Officer
              Name]
            </p>
            <p>
              <strong className="text-white">Designation:</strong> [Grievance
              Officer Designation]
            </p>
            <p>
              <strong className="text-white">Email:</strong> [Grievance Officer
              Email]
            </p>
            <p>
              <strong className="text-white">Phone:</strong> [Grievance Officer
              Phone]
            </p>
            <p>
              <strong className="text-white">Address:</strong> [Full Business
              Address]
            </p>
          </div>
        </section>

        <section className="space-y-3">
          <h2 className="font-serif text-xl font-semibold text-white">
            8. Contact
          </h2>
          <p>
            Support Email:{" "}
            <a
              href="mailto:vinayvadla2580@gmail.com"
              className="text-white underline underline-offset-2"
            >
              vinayvadla2580@gmail.com
            </a>{" "}
            &middot; Support Phone: [Support Phone Number] &middot;{" "}
            <Link href="/contact" className="text-white underline underline-offset-2">
              Contact Page
            </Link>
          </p>
        </section>
      </div>
    </main>
  );
}
