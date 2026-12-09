"use client";

import * as React from "react";
import Link from "next/link";
import { Menu, X } from "lucide-react";
import { LINKS } from "@/lib/assets";
import { buttonVariants } from "@/components/ui/button";
import { cn } from "@/lib/utils";

const NAV_ITEMS = [
  { label: "Features", href: "/#features" },
  { label: "Pricing", href: "/pricing" },
  { label: "About", href: "/about" },
  { label: "Contact", href: "/contact" },
];

export function Navbar() {
  const [mobileOpen, setMobileOpen] = React.useState(false);

  return (
    <header className="sticky top-0 z-50 w-full border-b border-white/10 bg-black/80 backdrop-blur-xl">
      <div className="mx-auto grid h-16 max-w-6xl grid-cols-2 items-center px-4 sm:px-6 md:grid-cols-3">
        <Link
          href="/"
          className="flex items-center gap-2.5 text-white focus-visible:outline-none"
        >
          <span className="grid h-8 w-8 place-items-center rounded-full border border-crimson/50 bg-surface-elevated font-sans text-sm font-bold text-crimson-bright">
            V
          </span>
          <span className="font-serif text-lg font-semibold tracking-tight">
            Veerya Charya
          </span>
        </Link>

        <nav
          className="hidden items-center justify-center gap-7 md:flex"
          aria-label="Primary"
        >
          {NAV_ITEMS.map((item) => (
            <Link
              key={item.href}
              href={item.href}
              className="text-sm font-medium text-white/65 transition-colors hover:text-white"
            >
              {item.label}
            </Link>
          ))}
        </nav>

        <div className="hidden items-center justify-end gap-3 md:flex">
          <a
            href={LINKS.githubRepo}
            target="_blank"
            rel="noopener noreferrer"
            className="text-sm font-medium text-white/70 transition-colors hover:text-white"
          >
            GitHub
          </a>
          <Link
            href="/#download"
            className={cn(
              buttonVariants({ variant: "primary", size: "sm" }),
              "px-4 font-medium"
            )}
          >
            Get App
          </Link>
        </div>

        <div className="flex justify-end md:hidden">
          <button
            type="button"
            className="inline-flex h-10 w-10 items-center justify-center rounded-xl border border-white/10 bg-surface text-white cursor-pointer"
            aria-label={mobileOpen ? "Close menu" : "Open menu"}
            aria-expanded={mobileOpen}
            onClick={() => setMobileOpen((prev) => !prev)}
          >
            {mobileOpen ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
          </button>
        </div>
      </div>

      {mobileOpen ? (
        <div className="border-t border-white/10 bg-black/95 px-4 py-4 md:hidden">
          <nav className="flex flex-col gap-3" aria-label="Mobile">
            {NAV_ITEMS.map((item) => (
              <Link
                key={item.href}
                href={item.href}
                onClick={() => setMobileOpen(false)}
                className="rounded-lg px-2 py-1.5 text-sm font-medium text-white/80 hover:bg-white/5 hover:text-white"
              >
                {item.label}
              </Link>
            ))}
            <div className="mt-2 grid grid-cols-2 gap-2">
              <Link
                href="/#download"
                onClick={() => setMobileOpen(false)}
                className={cn(buttonVariants({ variant: "primary", size: "md" }))}
              >
                Indus Appstore
              </Link>
              <a
                href={LINKS.githubRepo}
                target="_blank"
                rel="noopener noreferrer"
                className={cn(buttonVariants({ variant: "glass", size: "md" }))}
              >
                GitHub
              </a>
            </div>
          </nav>
        </div>
      ) : null}
    </header>
  );
}
