import Link from "next/link";
import { Download } from "lucide-react";
import { APK_FILENAME, LINKS, withBasePath } from "@/lib/assets";

export function Navbar() {
  return (
    <header className="sticky top-0 z-40 w-full border-b border-[#1A1A1A] bg-black/90 backdrop-blur-md">
      <div className="mx-auto flex h-16 max-w-6xl items-center justify-between px-5 sm:px-8">
        <Link
          href="/"
          className="inline-flex items-center gap-2.5 text-white transition-opacity hover:opacity-80"
        >
          <span className="flex h-7 w-7 items-center justify-center rounded-md border border-[#222222] bg-[#050505]">
            <img
              src={withBasePath("/assets/logo-mark.png")}
              alt="VeeryaCharya emblem"
              className="h-4 w-4 object-contain"
            />
          </span>
          <span className="font-mono text-xs font-bold uppercase tracking-[0.18em] text-white">
            VEERYACHARYA
          </span>
        </Link>

        <a
          href={LINKS.directApk}
          download={APK_FILENAME}
          className="inline-flex h-9 items-center gap-2 rounded-md border border-[#222222] bg-[#0A0A0A] px-3.5 font-mono text-[11px] font-medium uppercase tracking-wider text-white transition-colors hover:border-[#EF233C] hover:text-white"
        >
          <Download className="h-3.5 w-3.5 text-[#EF233C]" aria-hidden="true" />
          <span>Download v1.0.0</span>
        </a>
      </div>
    </header>
  );
}
