import { HeroSection } from "@/components/sections/HeroSection";
import { BentoFeatures } from "@/components/sections/BentoFeatures";
import { DownloadAndFaq } from "@/components/sections/DownloadAndFaq";

export default function HomePage() {
  return (
    <main className="bg-black text-white">
      <HeroSection />
      <BentoFeatures />
      <DownloadAndFaq />
    </main>
  );
}
