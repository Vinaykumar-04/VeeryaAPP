"use client";

import * as React from "react";
import { AnimatePresence, motion } from "framer-motion";
import { CheckCircle2, Download, X } from "lucide-react";
import { APK_FILENAME, LINKS } from "@/lib/assets";
import { APK_DOWNLOAD_EVENT } from "@/components/ui/apk-download-link";

export function DownloadFeedbackNotice() {
  const [visible, setVisible] = React.useState(false);

  React.useEffect(() => {
    const onDownload = () => {
      setVisible(true);
    };
    window.addEventListener(APK_DOWNLOAD_EVENT, onDownload);
    return () => window.removeEventListener(APK_DOWNLOAD_EVENT, onDownload);
  }, []);

  return (
    <AnimatePresence>
      {visible ? (
        <motion.div
          role="status"
          aria-live="polite"
          initial={{ opacity: 0, y: 16, scale: 0.98 }}
          animate={{ opacity: 1, y: 0, scale: 1 }}
          exit={{ opacity: 0, y: 12, scale: 0.98 }}
          transition={{ duration: 0.22, ease: [0.16, 1, 0.3, 1] }}
          className="fixed bottom-4 right-4 left-4 z-50 ml-auto max-w-md rounded-2xl border border-crimson-bright/60 bg-black/95 p-5 shadow-[0_18px_48px_rgba(239,35,60,0.22)] backdrop-blur-md sm:left-auto sm:right-6 sm:bottom-6"
        >
          <div className="flex items-start gap-3">
            <div className="mt-0.5 flex h-9 w-9 shrink-0 items-center justify-center rounded-full border border-crimson-bright/40 bg-crimson/15 text-crimson-bright">
              <CheckCircle2 className="h-5 w-5" aria-hidden="true" />
            </div>

            <div className="min-w-0 flex-1 space-y-1.5">
              <div className="flex items-start justify-between gap-2">
                <p className="text-sm font-semibold text-white">
                  Downloading Veerya Charya v1.0.0
                </p>
                <button
                  type="button"
                  onClick={() => setVisible(false)}
                  aria-label="Dismiss download message"
                  className="-mr-1 -mt-1 rounded-full p-1 text-white/60 transition-colors hover:text-white cursor-pointer"
                >
                  <X className="h-4 w-4" aria-hidden="true" />
                </button>
              </div>

              <p className="text-xs leading-relaxed text-white/75">
                <span className="font-mono text-white/90">{APK_FILENAME}</span>{" "}
                (7.04 MB) is saving to your device. Open the file from your
                Downloads folder or notification bar and allow{" "}
                <span className="text-white/90">&ldquo;Install unknown apps&rdquo;</span>{" "}
                if Android asks.
              </p>

              <div className="flex flex-wrap items-center gap-3 pt-1">
                <a
                  href={LINKS.directApk}
                  download={APK_FILENAME}
                  className="inline-flex items-center gap-1.5 text-xs font-semibold uppercase tracking-wider text-crimson-bright transition-opacity hover:opacity-80"
                >
                  <Download className="h-3.5 w-3.5" aria-hidden="true" />
                  <span>Download Again</span>
                </a>
                <button
                  type="button"
                  onClick={() => setVisible(false)}
                  className="text-xs font-medium uppercase tracking-wider text-white/60 transition-colors hover:text-white cursor-pointer"
                >
                  Got it
                </button>
              </div>
            </div>
          </div>
        </motion.div>
      ) : null}
    </AnimatePresence>
  );
}
