import { HeroSection } from "@/components/sections/HeroSection";
import { TrustMarquee } from "@/components/sections/TrustMarquee";
import { BentoFeatures } from "@/components/sections/BentoFeatures";
import { ProductWalkthrough } from "@/components/sections/ProductWalkthrough";
import { DownloadAndFaq } from "@/components/sections/DownloadAndFaq";
import { FooterCta } from "@/components/sections/FooterCta";

export default function HomePage() {
  return (
    <main className="bg-black text-white">
      <HeroSection />
      <TrustMarquee />
      <BentoFeatures />
      <ProductWalkthrough />
      <DownloadAndFaq />
      <FooterCta />
    </main>
  );
}
