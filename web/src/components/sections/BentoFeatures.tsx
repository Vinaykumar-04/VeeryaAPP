const PILLARS = [
  {
    index: "01",
    name: "Train",
    summary: "Hypertrophy splits, set/load logging, and 3D muscle anatomy heatmap.",
    specs: ["Split Builder", "1RM Progression", "3D Anatomy"],
  },
  {
    index: "02",
    name: "Fuel",
    summary: "Calorie and macro tracking with offline fallback.",
    specs: ["Katch-McArdle", "Protein / Carbs / Fat", "Offline Estimate"],
  },
  {
    index: "03",
    name: "Charya",
    summary: "Daily non-negotiables, habits, and streak discipline.",
    specs: ["Daily Schedules", "Streak Matrix", "Zero Noise"],
  },
];

export function BentoFeatures() {
  return (
    <section id="modules" className="bg-black py-16 sm:py-24">
      <div className="mx-auto max-w-6xl px-5 sm:px-8">
        <div className="mb-10 flex flex-col justify-between gap-3 sm:flex-row sm:items-end">
          <div>
            <p className="font-mono text-[11px] uppercase tracking-[0.18em] text-white/45">
              Core Architecture
            </p>
            <h2 className="mt-2 text-2xl font-semibold tracking-tight text-white sm:text-3xl">
              Three modules. Nothing extraneous.
            </h2>
          </div>
          <p className="font-mono text-xs text-white/45">
            Native Kotlin &bull; Jetpack Compose
          </p>
        </div>

        <div className="grid grid-cols-1 gap-px overflow-hidden rounded-xl border border-[#1A1A1A] bg-[#1A1A1A] md:grid-cols-3">
          {PILLARS.map((pillar) => (
            <div
              key={pillar.name}
              className="flex flex-col justify-between bg-[#050505] p-7 transition-colors hover:bg-[#0A0A0A] sm:p-8"
            >
              <div>
                <div className="flex items-center justify-between font-mono text-[11px] uppercase tracking-widest">
                  <span className="text-white/40">{pillar.index}</span>
                  <span className="h-1.5 w-1.5 rounded-full bg-[#EF233C]/80" aria-hidden="true" />
                </div>

                <h3 className="mt-6 text-xl font-semibold tracking-tight text-white">
                  {pillar.name}
                </h3>

                <p className="mt-2.5 text-sm leading-relaxed text-white/60">
                  {pillar.summary}
                </p>
              </div>

              <div className="mt-8 flex flex-wrap gap-x-4 gap-y-1 border-t border-[#1A1A1A] pt-4 font-mono text-[11px] text-white/45">
                {pillar.specs.map((spec) => (
                  <span key={spec}>{spec}</span>
                ))}
              </div>
            </div>
          ))}
        </div>
      </div>
    </section>
  );
}
