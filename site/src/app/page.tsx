import { SiteHeader } from "@/components/site-header";
import { HeroSection } from "@/components/sections/hero";
import { ScreensSection } from "@/components/sections/screens";
import { StatementSection } from "@/components/sections/statement";
import { TourSection } from "@/components/sections/tour";
import { DownloadSection } from "@/components/sections/download";
import { QuestionsSection } from "@/components/sections/questions";
import { SiteFooter } from "@/components/sections/site-footer";

export default function Home() {
  return (
    <>
      <SiteHeader />
      <main id="top">
        <HeroSection />
        <ScreensSection />
        <StatementSection />
        <TourSection />
        <DownloadSection />
        <QuestionsSection />
        <SiteFooter />
      </main>
    </>
  );
}
