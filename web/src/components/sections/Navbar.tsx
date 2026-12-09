"use client";

import * as React from "react";
import { Download, Github, Menu, X } from "lucide-react";
import { LINKS } from "@/lib/assets";
import { buttonVariants } from "@/components/ui/button";
import { cn } from "@/lib/utils";

const NAV_ITEMS = [
  { label: "Features", href: "#features" },
  { label: "Walkthrough", href: "#walkthrough" },
  { label: "Download", href: "#download" },
  { label: "FAQ", href: "#faq" },
];

export function Navbar() {
  const [mobileOpen, setMobileOpen] = React.useState(false);

  return (
    <header className="sticky top-0 z-50 w-full border-b border-white/10 bg-black/75 backdrop-blur-xl">
      <div className="mx-auto flex h-16 max-w-6xl items-center justify-between px-4 sm:px-6">
        <a
          href="#"
          className="flex items-center gap-2.5 text-white focus-visible:outline-none"
        >
          <span className="grid h-8 w-8 place-items-center rounded-full border border-crimson/50 bg-surface-elevated font-sans text-sm font-bold text-crimson-bright">
            V
          </span>
          <span className="font-serif text-lg font-semibold tracking-tight">
            Veerya Charya
          </span>
        </a>

        <nav className="hidden items-center gap-7 md:flex" aria-label="Primary">
          {NAV_ITEMS.map((item) => (
            <a
              key={item.href}
              href={item.href}
              className="text-sm font-medium text-white/70 transition-colors hover:text-white"
            >
              {item.label}
            </a>
          ))}
        </nav>

        <div className="hidden items-center gap-2.5 md:flex">
          <a
            href={LINKS.githubRepo}
            target="_blank"
            rel="noopener noreferrer"
            className={cn(buttonVariants({ variant: "glass", size: "sm" }))}
          >
            <Github className="h-3.5 w-3.5" aria-hidden="true" />
            <span>GitHub</span>
          </a>
          <a
            href={LINKS.indusStore}
            className={cn(buttonVariants({ variant: "primary", size: "sm" }))}
          >
            <Download className="h-3.5 w-3.5" aria-hidden="true" />
            <span>Indus Appstore</span>
          </a>
        </div>

        <button
          type="button"
          className="inline-flex h-10 w-10 items-center justify-center rounded-xl border border-white/10 bg-surface text-white md:hidden cursor-pointer"
          aria-label={mobileOpen ? "Close menu" : "Open menu"}
          aria-expanded={mobileOpen}
          onClick={() => setMobileOpen((prev) => !prev)}
        >
          {mobileOpen ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
        </button>
      </div>

      {mobileOpen ? (
        <div className="border-t border-white/10 bg-black/95 px-4 py-4 md:hidden">
          <nav className="flex flex-col gap-3" aria-label="Mobile">
            {NAV_ITEMS.map((item) => (
              <a
                key={item.href}
                href={item.href}
                onClick={() => setMobileOpen(false)}
                className="rounded-lg px-2 py-1.5 text-sm font-medium text-white/80 hover:bg-white/5 hover:text-white"
              >
                {item.label}
              </a>
            ))}
            <div className="mt-2 flex flex-col gap-2">
              <a
                href={LINKS.indusStore}
                onClick={() => setMobileOpen(false)}
                className={cn(buttonVariants({ variant: "primary", size: "md" }), "w-full")}
              >
                <Download className="h-4 w-4" aria-hidden="true" />
                <span>Download on Indus Appstore</span>
              </a>
              <a
                href={LINKS.githubRepo}
                target="_blank"
                rel="noopener noreferrer"
                className={cn(buttonVariants({ variant: "glass", size: "md" }), "w-full")}
              >
                <Github className="h-4 w-4" aria-hidden="true" />
                <span>Star / Download on GitHub</span>
              </a>
            </div>
          </nav>
        </div>
      ) : null}
    </header>
  );
}
