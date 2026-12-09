import * as React from "react";
import { cn } from "@/lib/utils";

export function BentoGrid({
  children,
  className,
}: {
  children: React.ReactNode;
  className?: string;
}) {
  return (
    <div
      className={cn(
        "grid w-full auto-rows-[minmax(18rem,auto)] grid-cols-1 gap-4 md:grid-cols-3",
        className
      )}
    >
      {children}
    </div>
  );
}

export function BentoCard({
  name,
  className,
  background,
  Icon,
  description,
  tag,
}: {
  name: string;
  className?: string;
  background?: React.ReactNode;
  Icon: React.ElementType;
  description: string;
  tag?: string;
}) {
  return (
    <div
      className={cn(
        "group relative flex flex-col justify-between overflow-hidden rounded-2xl border border-white/12 bg-surface p-6 transition-colors duration-200 hover:border-crimson/45",
        className
      )}
    >
      <div className="pointer-events-none absolute inset-0 overflow-hidden">
        {background}
      </div>

      <div className="relative z-10 flex items-center justify-between">
        <div className="flex h-10 w-10 items-center justify-center rounded-xl border border-white/10 bg-surface-elevated text-crimson-bright transition-transform duration-200 group-hover:scale-105">
          <Icon className="h-5 w-5" aria-hidden="true" />
        </div>
        {tag ? (
          <span className="rounded-full border border-white/10 bg-black/60 px-3 py-1 text-[11px] font-semibold uppercase tracking-wider text-white/70">
            {tag}
          </span>
        ) : null}
      </div>

      <div className="relative z-10 mt-12">
        <h3 className="font-serif text-xl font-semibold tracking-tight text-white">
          {name}
        </h3>
        <p className="mt-2 text-sm leading-relaxed text-white/70">
          {description}
        </p>
      </div>
    </div>
  );
}
