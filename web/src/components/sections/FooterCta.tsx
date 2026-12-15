import { LINKS } from "@/lib/assets";
import { buttonVariants } from "@/components/ui/button";
import { ApkDownloadLink } from "@/components/ui/apk-download-link";
import { cn } from "@/lib/utils";

export function FooterCta() {
  return (
    <section className="border-t border-white/10 bg-black">
      <div className="mx-auto max-w-6xl px-4 py-20 sm:px-6">
        <div className="mx-auto max-w-3xl rounded-3xl border border-white/12 bg-surface px-6 py-12 text-center sm:px-12">
          <p className="mb-2 text-xs font-semibold uppercase tracking-[0.2em] text-crimson-bright">
            OUT NOW &bull; DOWNLOAD FREE
          </p>
          <h2 className="font-serif text-3xl font-bold tracking-tight text-white sm:text-4xl">
            v1.0.0 is live &mdash; start your Charya today.
          </h2>
          <p className="mx-auto mt-3 max-w-xl text-base text-white/65">
            No ads. No subscriptions. Install the signed Veerya Charya v1.0.0
            Android APK directly or view release notes on GitHub.
          </p>

          <div className="mx-auto mt-8 grid max-w-lg grid-cols-1 gap-3 sm:grid-cols-2">
            <ApkDownloadLink
              source="footer-cta"
              className={cn(buttonVariants({ variant: "primary", size: "lg" }), "w-full font-medium")}
            >
              Download v1.0.0 &mdash; Out Now
            </ApkDownloadLink>
            <a
              href={LINKS.githubReleases}
              target="_blank"
              rel="noopener noreferrer"
              className={cn(buttonVariants({ variant: "glass", size: "lg" }), "w-full font-medium")}
            >
              Release v1.0.0
            </a>
          </div>
        </div>
      </div>
    </section>
  );
}
