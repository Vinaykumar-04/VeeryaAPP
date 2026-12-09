import { LINKS } from "@/lib/assets";
import { buttonVariants } from "@/components/ui/button";
import { cn } from "@/lib/utils";

export function FooterCta() {
  return (
    <footer className="border-t border-white/10 bg-black">
      <div className="mx-auto max-w-6xl px-4 py-20 sm:px-6">
        <div className="mx-auto max-w-3xl rounded-3xl border border-white/12 bg-surface px-6 py-12 text-center sm:px-12">
          <h2 className="font-serif text-3xl font-bold tracking-tight text-white sm:text-4xl">
            Begin your Charya on December 15.
          </h2>
          <p className="mx-auto mt-3 max-w-xl text-base text-white/65">
            Download Veerya Charya v1.0.0 on Indus Appstore or explore the
            repository on GitHub.
          </p>

          <div className="mx-auto mt-8 grid max-w-md grid-cols-1 gap-3 sm:grid-cols-2">
            <a
              href={LINKS.indusStore}
              className={cn(buttonVariants({ variant: "primary", size: "lg" }), "w-full font-medium")}
            >
              Indus Appstore
            </a>
            <a
              href={LINKS.githubRepo}
              target="_blank"
              rel="noopener noreferrer"
              className={cn(buttonVariants({ variant: "glass", size: "lg" }), "w-full font-medium")}
            >
              GitHub
            </a>
          </div>
        </div>

        <div className="mt-12 flex flex-col items-center justify-between gap-4 border-t border-white/10 pt-8 text-xs text-white/50 sm:flex-row">
          <span>
            &copy; 2026 Veerya Charya &middot; com.aistudio.veeryacharya.kvnrqt
          </span>
          <div className="flex flex-wrap items-center gap-6">
            <a href={LINKS.privacy} className="transition-colors hover:text-white">
              Privacy Policy
            </a>
            <a
              href={LINKS.githubRepo}
              target="_blank"
              rel="noopener noreferrer"
              className="transition-colors hover:text-white"
            >
              GitHub
            </a>
            <a href={LINKS.supportEmail} className="transition-colors hover:text-white">
              Support
            </a>
          </div>
        </div>
      </div>
    </footer>
  );
}
