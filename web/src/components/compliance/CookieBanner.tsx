"use client";

import * as React from "react";
import Link from "next/link";
import { buttonVariants } from "@/components/ui/button";
import { cn } from "@/lib/utils";

const CONSENT_KEY = "veerya_cookie_consent";

export function CookieBanner() {
  const [visible, setVisible] = React.useState(false);

  React.useEffect(() => {
    const saved = window.localStorage.getItem(CONSENT_KEY);
    if (!saved) {
      setVisible(true);
    }

    const onOpenPrefs = () => setVisible(true);
    window.addEventListener("veerya:open-cookie-prefs", onOpenPrefs);
    return () =>
      window.removeEventListener("veerya:open-cookie-prefs", onOpenPrefs);
  }, []);

  function handleChoice(choice: "accepted" | "rejected") {
    window.localStorage.setItem(CONSENT_KEY, choice);
    setVisible(false);
  }

  if (!visible) return null;

  return (
    <div
      role="dialog"
      aria-label="Cookie and tracker consent"
      className="fixed bottom-4 left-4 right-4 z-50 mx-auto max-w-3xl rounded-2xl border border-white/15 bg-surface/95 p-5 shadow-2xl backdrop-blur-xl sm:p-6"
    >
      <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
        <div className="space-y-1.5 text-sm">
          <p className="font-semibold text-white">Cookie &amp; Privacy Notice</p>
          <p className="text-xs leading-relaxed text-white/70">
            This site currently loads zero third-party analytics or ad pixels.
            We only use essential browser storage to remember your choice below.
            If optional analytics are added later, they will stay disabled
            unless you click Accept.{" "}
            <Link
              href="/privacy"
              className="text-white underline underline-offset-2 hover:text-crimson-bright"
            >
              Read Privacy Policy
            </Link>
            .
          </p>
        </div>

        <div className="flex shrink-0 items-center gap-2.5">
          <button
            type="button"
            onClick={() => handleChoice("rejected")}
            className={cn(
              buttonVariants({ variant: "glass", size: "sm" }),
              "min-w-[92px]"
            )}
          >
            Reject
          </button>
          <button
            type="button"
            onClick={() => handleChoice("accepted")}
            className={cn(
              buttonVariants({ variant: "primary", size: "sm" }),
              "min-w-[92px]"
            )}
          >
            Accept
          </button>
        </div>
      </div>
    </div>
  );
}
