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
      className="fixed bottom-4 left-4 right-4 z-50 max-w-sm rounded-lg border border-white/[0.08] bg-[#111114]/95 p-4 backdrop-blur-md sm:left-6 sm:right-auto"
    >
      <div className="space-y-3">
        <p className="text-xs leading-[1.55] text-[#A1A1AA]">
          Zero analytics or ad pixels. Essential storage only.{" "}
          <Link
            href="/privacy"
            className="text-[#FAFAFA] underline underline-offset-2 hover:text-[#EF4444]"
          >
            Privacy
          </Link>
        </p>

        <div className="flex items-center gap-2">
          <button
            type="button"
            onClick={() => handleChoice("rejected")}
            className="h-8 flex-1 rounded-md border border-white/[0.08] bg-[#09090B] text-xs font-medium text-[#A1A1AA] transition-colors hover:border-white/20 hover:text-[#FAFAFA] cursor-pointer"
          >
            Reject
          </button>
          <button
            type="button"
            onClick={() => handleChoice("accepted")}
            className="h-8 flex-1 rounded-md bg-[#DC2626] text-xs font-medium text-[#FAFAFA] transition-colors hover:bg-[#EF4444] cursor-pointer"
          >
            Accept
          </button>
        </div>
      </div>
    </div>
  );
}
