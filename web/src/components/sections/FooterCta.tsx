import { Download, Github } from "lucide-react";
import { LINKS } from "@/lib/assets";
import { buttonVariants } from "@/components/ui/button";
import { cn } from "@/lib/utils";

export function FooterCta() {
  return (
    <footer className="border-t border-white/10 bg-black">
      <div className="mx-auto max-w-6xl px-4 py-16 sm:px-6">
        <div className="flex flex-col items-start justify-between gap-8 rounded-3xl border border-white/12 bg-surface p-8 sm:p-12 lg:flex-row lg:items-center">
          <div className="max-w-xl">
            <h2 className="font-serif text-3xl font-bold tracking-tight text-white sm:text-4xl">
              Begin your Charya on December 15.
            </h2>
            <p className="mt-3 text-base text-white/70">
              Download Veerya Charya v1.0.0 on Indus Appstore or star the
              open-source repository on GitHub.
            </p>
          </div>

          <div className="flex flex-wrap gap-3">
            <a
              href={LINKS.indusStore}
              className={cn(buttonVariants({ variant: "primary", size: "lg" }))}
            >
              <Download className="h-4 w-4" aria-hidden="true" />
              <span>Download on Indus Appstore</span>
            </a>
            <a
              href={LINKS.githubRepo}
              target="_blank"
              rel="noopener noreferrer"
              className={cn(buttonVariants({ variant: "glass", size: "lg" }))}
            >
              <Github className="h-4 w-4" aria-hidden="true" />
              <span>Get on GitHub</span>
            </a>
          </div>
        </div>

        <div className="mt-12 flex flex-col items-center justify-between gap-4 border-t border-white/10 pt-8 text-xs text-white/50 sm:flex-row">
          <span>
            &copy; 2026 Veerya Charya &middot; com.aistudio.veeryacharya.kvnrqt
          </span>
          <div className="flex flex-wrap items-center gap-6">
            <a href={LINKS.privacy} className="hover:text-white transition-colors">
              Privacy Policy
            </a>
            <a
              href={LINKS.githubRepo}
              target="_blank"
              rel="noopener noreferrer"
              className="hover:text-white transition-colors"
            >
              GitHub
            </a>
            <a href={LINKS.supportEmail} className="hover:text-white transition-colors">
              Support
            </a>
          </div>
        </div>
      </div>
    </footer>
  );
}
