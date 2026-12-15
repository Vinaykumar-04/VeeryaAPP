import { HeroSection } from "@/components/sections/HeroSection";
import { BentoFeatures } from "@/components/sections/BentoFeatures";

export default function HomePage() {
  return (
    <main className="bg-black text-white">
      <HeroSection />
      <BentoFeatures />
    </main>
  );
}
