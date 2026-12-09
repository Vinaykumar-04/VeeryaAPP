"use client";

import * as React from "react";
import { ChevronDown } from "lucide-react";
import { cn } from "@/lib/utils";

interface AccordionItemProps {
  question: string;
  answer: string;
  defaultOpen?: boolean;
}

export function AccordionItem({
  question,
  answer,
  defaultOpen = false,
}: AccordionItemProps) {
  const [open, setOpen] = React.useState(defaultOpen);
  const contentId = React.useId();

  return (
    <div className="rounded-2xl border border-white/10 bg-surface transition-colors hover:border-white/20">
      <button
        type="button"
        aria-expanded={open}
        aria-controls={contentId}
        onClick={() => setOpen((prev) => !prev)}
        className="flex w-full items-center justify-between gap-4 px-6 py-5 text-left text-base font-medium text-white cursor-pointer"
      >
        <span>{question}</span>
        <ChevronDown
          className={cn(
            "h-4 w-4 shrink-0 text-white/60 transition-transform duration-200",
            open && "rotate-180 text-crimson-bright"
          )}
          aria-hidden="true"
        />
      </button>
      <div
        id={contentId}
        hidden={!open}
        className={cn(
          "px-6 pb-5 text-sm leading-relaxed text-white/70",
          !open && "hidden"
        )}
      >
        {answer}
      </div>
    </div>
  );
}
