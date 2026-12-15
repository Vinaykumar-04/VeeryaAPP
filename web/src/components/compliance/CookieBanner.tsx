"use client";

import * as React from "react";
import Link from "next/link";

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
      className="fixed bottom-4 left-4 right-4 z-50 max-w-sm rounded-lg border border-[#222222] bg-[#050505]/95 p-3.5 backdrop-blur-md sm:left-6 sm:right-auto"
    >
      <div className="space-y-2.5">
        <p className="text-[11px] leading-relaxed text-white/65">
          Zero analytics or ad pixels. Essential storage only.{" "}
          <Link
            href="/privacy"
            className="text-white underline underline-offset-2 hover:text-[#EF233C]"
          >
            Privacy Policy
          </Link>
        </p>

        <div className="flex items-center gap-2 font-mono">
          <button
            type="button"
            onClick={() => handleChoice("rejected")}
            className="h-7 flex-1 rounded border border-[#222222] bg-black text-[11px] uppercase tracking-wider text-white/75 transition-colors hover:border-white/35 hover:text-white cursor-pointer"
          >
            Reject
          </button>
          <button
            type="button"
            onClick={() => handleChoice("accepted")}
            className="h-7 flex-1 rounded bg-[#EF233C] text-[11px] uppercase tracking-wider text-white transition-colors hover:bg-[#D11A2A] cursor-pointer"
          >
            Accept
          </button>
        </div>
      </div>
    </div>
  );
}
