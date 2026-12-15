import Link from "next/link";
import { LINKS } from "@/lib/assets";

export function SiteFooter() {
  return (
    <footer className="border-t border-white/[0.08] bg-[#09090B]">
      <div className="mx-auto flex max-w-5xl flex-col items-start justify-between gap-4 px-6 py-8 text-xs text-[#A1A1AA] sm:flex-row sm:items-center">
        <span className="font-mono text-[#FAFAFA] tabular-nums">
          VeeryaCharya v1.0.0
        </span>

        <nav
          aria-label="Footer"
          className="flex flex-wrap items-center gap-x-6 gap-y-2"
        >
          <Link href="/privacy" className="transition-colors hover:text-[#FAFAFA]">
            Privacy
          </Link>
          <Link href="/terms" className="transition-colors hover:text-[#FAFAFA]">
            Terms
          </Link>
          <a
            href={LINKS.githubRepo}
            target="_blank"
            rel="noopener noreferrer"
            className="transition-colors hover:text-[#FAFAFA]"
          >
            GitHub
          </a>
        </nav>
      </div>
    </footer>
  );
}
