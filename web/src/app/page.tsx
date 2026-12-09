import { Navbar } from "@/components/sections/Navbar";
import { HeroSection } from "@/components/sections/HeroSection";
import { TrustMarquee } from "@/components/sections/TrustMarquee";
import { BentoFeatures } from "@/components/sections/BentoFeatures";
import { ProductWalkthrough } from "@/components/sections/ProductWalkthrough";
import { DownloadAndFaq } from "@/components/sections/DownloadAndFaq";
import { FooterCta } from "@/components/sections/FooterCta";

export default function HomePage() {
  return (
    <div className="min-h-screen bg-black text-white">
      <Navbar />
      <main>
        <HeroSection />
        <TrustMarquee />
        <BentoFeatures />
        <ProductWalkthrough />
        <DownloadAndFaq />
      </main>
      <FooterCta />
    </div>
  );
}
