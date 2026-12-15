import Link from "next/link";
import { Download } from "lucide-react";
import { APK_FILENAME, LINKS, withBasePath } from "@/lib/assets";

export function Navbar() {
  return (
    <header className="sticky top-0 z-40 w-full border-b border-white/[0.08] bg-[#09090B]/90 backdrop-blur-md">
      <div className="mx-auto flex h-16 max-w-5xl items-center justify-between px-6">
        <Link
          href="/"
          className="inline-flex items-center gap-2.5 text-[#FAFAFA] transition-opacity hover:opacity-80"
        >
          <span className="flex h-7 w-7 items-center justify-center rounded-md border border-white/[0.08] bg-[#111114]">
            <img
              src={withBasePath("/assets/logo-mark.png")}
              alt="VeeryaCharya mark"
              className="h-4 w-4 object-contain"
            />
          </span>
          <span className="font-mono text-xs font-semibold uppercase tracking-[0.16em] text-[#FAFAFA]">
            VEERYACHARYA
          </span>
        </Link>

        <a
          href={LINKS.directApk}
          download={APK_FILENAME}
          className="inline-flex h-9 items-center gap-2 rounded-md border border-white/[0.08] bg-[#111114] px-3.5 font-mono text-xs font-medium text-[#FAFAFA] tabular-nums transition-colors hover:border-white/20 hover:bg-[#18181D]"
        >
          <Download className="h-3.5 w-3.5 text-[#EF4444]" strokeWidth={1.75} aria-hidden="true" />
          <span>Download v1.0.0</span>
        </a>
      </div>
    </header>
  );
}
