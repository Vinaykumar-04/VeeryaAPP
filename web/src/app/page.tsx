import { HeroSection } from "@/components/sections/HeroSection";
import { BentoFeatures } from "@/components/sections/BentoFeatures";

export default function HomePage() {
  return (
    <main className="bg-[#09090B] text-[#FAFAFA]">
      <HeroSection />
      <BentoFeatures />
    </main>
  );
}
