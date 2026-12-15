import { CheckCircle2, Dumbbell, Flame } from "lucide-react";

const MODULES = [
  {
    name: "Train",
    icon: Dumbbell,
    description:
      "Hypertrophy splits, set and load logging, and a 3D muscle anatomy heatmap.",
  },
  {
    name: "Fuel",
    icon: Flame,
    description:
      "Katch-McArdle calorie and macro tracking with instant offline estimation.",
  },
  {
    name: "Charya",
    icon: CheckCircle2,
    description:
      "Daily non-negotiables, scheduled habits, and automatic streak discipline.",
  },
];

export function BentoFeatures() {
  return (
    <section id="modules" className="bg-[#09090B] py-20 sm:py-24">
      <div className="mx-auto max-w-5xl px-6">
        <div className="mb-10 max-w-xl">
          <p className="font-mono text-xs uppercase tracking-[0.14em] text-[#A1A1AA]">
            Core Modules
          </p>
          <h2 className="mt-3 text-2xl font-semibold leading-[1.15] tracking-[-0.025em] text-[#FAFAFA] sm:text-3xl">
            Three focused systems. Zero clutter.
          </h2>
        </div>

        <div className="grid grid-cols-1 gap-5 md:grid-cols-3">
          {MODULES.map((mod) => {
            const Icon = mod.icon;
            return (
              <div
                key={mod.name}
                className="flex h-full flex-col rounded-xl border border-white/[0.08] bg-[#111114] p-6 sm:p-7"
              >
                <div className="flex h-9 w-9 items-center justify-center rounded-lg border border-white/[0.08] bg-[#09090B]">
                  <Icon
                    className="h-4 w-4 text-[#FAFAFA]"
                    strokeWidth={1.75}
                    aria-hidden="true"
                  />
                </div>

                <h3 className="mt-5 text-lg font-semibold leading-[1.2] tracking-[-0.02em] text-[#FAFAFA]">
                  {mod.name}
                </h3>

                <p className="mt-2 text-sm leading-[1.6] text-[#A1A1AA]">
                  {mod.description}
                </p>
              </div>
            );
          })}
        </div>
      </div>
    </section>
  );
}
