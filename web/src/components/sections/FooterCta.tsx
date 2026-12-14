import { LINKS } from "@/lib/assets";
import { buttonVariants } from "@/components/ui/button";
import { cn } from "@/lib/utils";

export function FooterCta() {
  return (
    <section className="border-t border-white/10 bg-black">
      <div className="mx-auto max-w-6xl px-4 py-20 sm:px-6">
        <div className="mx-auto max-w-3xl rounded-3xl border border-white/12 bg-surface px-6 py-12 text-center sm:px-12">
          <h2 className="font-serif text-3xl font-bold tracking-tight text-white sm:text-4xl">
            Begin your Charya on December 15.
          </h2>
          <p className="mx-auto mt-3 max-w-xl text-base text-white/65">
            Download the signed Veerya Charya v1.0.0 Android APK directly or
            read the release notes on GitHub. Indus Appstore is currently in
            review.
          </p>

          <div className="mx-auto mt-8 grid max-w-md grid-cols-1 gap-3 sm:grid-cols-2">
            <a
              href={LINKS.directApk}
              download="VeeryaAPP.apk"
              className={cn(buttonVariants({ variant: "primary", size: "lg" }), "w-full font-medium")}
            >
              Download APK (v1.0.0)
            </a>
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
