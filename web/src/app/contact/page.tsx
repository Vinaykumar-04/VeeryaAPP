"use client";

import * as React from "react";
import Link from "next/link";
import { buttonVariants } from "@/components/ui/button";
import { cn } from "@/lib/utils";

export default function ContactPage() {
  const [name, setName] = React.useState("");
  const [email, setEmail] = React.useState("");
  const [message, setMessage] = React.useState("");
  const [consent, setConsent] = React.useState(false);
  const [error, setError] = React.useState("");
  const [submitted, setSubmitted] = React.useState(false);

  function handleSubmit(e: React.FormEvent) {
    e.preventDefault();
    setError("");

    if (!name.trim() || !email.trim() || !message.trim()) {
      setError("Please fill in your name, email, and message.");
      return;
    }

    if (!consent) {
      setError(
        "Please tick the consent checkbox to confirm you agree to our Privacy Policy."
      );
      return;
    }

    const subject = encodeURIComponent(`Veerya Charya Support — ${name.trim()}`);
    const body = encodeURIComponent(
      `Name: ${name.trim()}\nEmail: ${email.trim()}\n\n${message.trim()}`
    );
    window.location.href = `mailto:vinayvadla2580@gmail.com?subject=${subject}&body=${body}`;
    setSubmitted(true);
  }

  return (
    <main className="mx-auto max-w-4xl px-4 py-16 sm:px-6 sm:py-20">
      <h1 className="font-serif text-3xl font-bold tracking-tight text-white sm:text-4xl">
        Contact &amp; Grievance Officer
      </h1>
      <p className="mt-3 text-base text-white/70">
        Reach our support team or Grievance Officer for account, billing, or
        data-privacy requests.
      </p>

      <div className="mt-10 grid grid-cols-1 gap-8 md:grid-cols-2">
        {/* Direct Contact & Grievance Officer */}
        <div className="space-y-6">
          <div className="rounded-2xl border border-white/12 bg-surface p-6 space-y-2 text-sm text-white/75">
            <h2 className="font-serif text-xl font-semibold text-white">
              Customer Support
            </h2>
            <p>
              <strong className="text-white">Legal Business Name:</strong>{" "}
              [Legal Business Name]
            </p>
            <p>
              <strong className="text-white">Address:</strong> [Full Business
              Address]
            </p>
            <p>
              <strong className="text-white">Email:</strong>{" "}
              <a
                href="mailto:vinayvadla2580@gmail.com"
                className="text-white underline underline-offset-2"
              >
                vinayvadla2580@gmail.com
              </a>
            </p>
            <p>
              <strong className="text-white">Phone:</strong> [Support Phone
              Number]
            </p>
          </div>

          <div className="rounded-2xl border border-white/12 bg-surface p-6 space-y-2 text-sm text-white/75">
            <h2 className="font-serif text-xl font-semibold text-white">
              Grievance Officer
            </h2>
            <p className="text-xs text-white/55">
              Designated under the Information Technology Act, 2000 &amp; DPDP
              Act, 2023.
            </p>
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
          </div>
        </div>

        {/* Minimal DPDP-Compliant Contact Form */}
        <form
          onSubmit={handleSubmit}
          noValidate
          className="rounded-2xl border border-white/12 bg-surface p-6 space-y-4"
        >
          <h2 className="font-serif text-xl font-semibold text-white">
            Send a Message
          </h2>
          <p className="text-xs text-white/60">
            We collect only your name, email, and message to respond to your
            inquiry.
          </p>

          <div>
            <label
              htmlFor="contact-name"
              className="mb-1.5 block text-xs font-medium text-white/80"
            >
              Name
            </label>
            <input
              id="contact-name"
              type="text"
              required
              value={name}
              onChange={(e) => setName(e.target.value)}
              placeholder="Your name"
              className="w-full rounded-xl border border-white/15 bg-black px-3.5 py-2.5 text-sm text-white placeholder:text-white/35 focus:border-crimson-bright focus:outline-none"
            />
          </div>

          <div>
            <label
              htmlFor="contact-email"
              className="mb-1.5 block text-xs font-medium text-white/80"
            >
              Email
            </label>
            <input
              id="contact-email"
              type="email"
              required
              value={email}
              onChange={(e) => setEmail(e.target.value)}
              placeholder="you@example.com"
              className="w-full rounded-xl border border-white/15 bg-black px-3.5 py-2.5 text-sm text-white placeholder:text-white/35 focus:border-crimson-bright focus:outline-none"
            />
          </div>

          <div>
            <label
              htmlFor="contact-message"
              className="mb-1.5 block text-xs font-medium text-white/80"
            >
              Message
            </label>
            <textarea
              id="contact-message"
              rows={4}
              required
              value={message}
              onChange={(e) => setMessage(e.target.value)}
              placeholder="How can we help?"
              className="w-full rounded-xl border border-white/15 bg-black px-3.5 py-2.5 text-sm text-white placeholder:text-white/35 focus:border-crimson-bright focus:outline-none"
            />
          </div>

          <div className="flex items-start gap-2.5 pt-1">
            <input
              id="contact-consent"
              type="checkbox"
              checked={consent}
              onChange={(e) => setConsent(e.target.checked)}
              className="mt-0.5 h-4 w-4 rounded border-white/30 bg-black accent-crimson cursor-pointer"
            />
            <label
              htmlFor="contact-consent"
              className="text-xs leading-relaxed text-white/70 cursor-pointer"
            >
              I consent to [Legal Business Name] using my name, email, and
              message solely to reply to my inquiry, as described in the{" "}
              <Link
                href="/privacy"
                className="text-white underline underline-offset-2"
              >
                Privacy Policy
              </Link>
              .
            </label>
          </div>

          {error ? (
            <p role="alert" className="text-xs font-medium text-crimson-bright">
              {error}
            </p>
          ) : null}

          {submitted ? (
            <p className="text-xs font-medium text-emerald-400">
              Your email app has been opened to send your message to
              vinayvadla2580@gmail.com.
            </p>
          ) : null}

          <button
            type="submit"
            className={cn(
              buttonVariants({ variant: "primary", size: "md" }),
              "w-full font-medium"
            )}
          >
            Send Message
          </button>
        </form>
      </div>
    </main>
  );
}
