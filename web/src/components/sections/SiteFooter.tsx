import Link from "next/link";
import { LINKS } from "@/lib/assets";

export function SiteFooter() {
  return (
    <footer className="border-t border-[#1A1A1A] bg-black">
      <div className="mx-auto flex max-w-6xl flex-col items-start justify-between gap-4 px-5 py-8 font-mono text-xs text-white/50 sm:flex-row sm:items-center sm:px-8">
        <span className="text-white/75">VeeryaCharya v1.0.0</span>

        <nav
          aria-label="Footer"
          className="flex flex-wrap items-center gap-x-6 gap-y-2"
        >
          <Link href="/privacy" className="transition-colors hover:text-white">
            Privacy Policy
          </Link>
          <Link href="/terms" className="transition-colors hover:text-white">
            Terms
          </Link>
          <a
            href={LINKS.githubRepo}
            target="_blank"
            rel="noopener noreferrer"
            className="transition-colors hover:text-white"
          >
            GitHub
          </a>
        </nav>
      </div>
    </footer>
  );
}
