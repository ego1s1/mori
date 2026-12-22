import Image from "next/image";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { HeroLoopCard } from "@/components/hero-loop-card";
import { asset, RELEASES_URL } from "@/lib/asset";
import { screenStyle } from "@/lib/screen-style";
import { ScrollAnchor } from "@/components/scroll-anchor";
import { ArrowRight, ChartColumn, Shapes, WifiOff, type LucideIcon } from "lucide-react";

const FEATURES = [
  { label: "Works fully offline", Icon: WifiOff },
  { label: "CBZ · CBR · CB7 · CBT", Icon: Shapes },
  { label: "Reading stats & streaks", Icon: ChartColumn },
] as const;

type Feature = (typeof FEATURES)[number];
type FeatureIcon = Feature["Icon"] & LucideIcon;

export function HeroSection() {
  return (
    <section className="screen" style={screenStyle({ h: 1, hm: 1 })}>
      <div className="wrap">
        <div className="grid min-h-0 flex-1 items-start gap-6 lg:grid-cols-12" data-enter>
          <div className="flex flex-col gap-5 md:gap-6 lg:col-span-7">
            <Badge variant="secondary" className="h-6 w-fit gap-2 px-3 text-[13px]">
              <span aria-hidden="true" className="size-1.5 rounded-full bg-primary" />
              Version 0.6.0
            </Badge>
            <h1 className="font-heading text-[38px] leading-[1.04] tracking-[-0.02em] text-balance md:text-[64px] lg:text-[clamp(56px,6vw,96px)]">
              Comic reader. <span className="text-primary italic">Android phones</span>
            </h1>
            <p className="max-w-[46ch] text-base leading-relaxed text-foreground md:text-[18px] lg:text-[20px]">
              Point Mori at a folder. It reads your CBZ, CBR, CB7 and CBT comics
              where they sit, and keeps your shelf on your device.
            </p>
            <ul className="flex flex-wrap gap-x-4 gap-y-2 lg:flex-col lg:gap-3">
              {FEATURES.map(({ label, Icon }: Feature) => {
                const FeatureGlyph: FeatureIcon = Icon;
                return (
                  <li key={label} className="flex items-center gap-3 text-[15px] text-foreground">
                    <FeatureGlyph className="size-4 shrink-0 text-primary" aria-hidden="true" />
                    {label}
                  </li>
                );
              })}
            </ul>
            <div className="flex flex-col flex-wrap gap-3 sm:flex-row">
              <Button nativeButton={false} render={<a href={RELEASES_URL} />} className="m-press h-12 w-full px-6 text-base sm:w-auto">
                Download the APK
                <ArrowRight className="transition-transform duration-150 group-hover/button:translate-x-0.5" />
              </Button>
              <Button
                nativeButton={false} render={<ScrollAnchor href="#screens" />}
                variant="outline"
                className="m-press h-12 w-full px-6 text-base sm:w-auto"
              >
                See screenshots
              </Button>
            </div>
            <div className="flex flex-wrap items-center gap-x-3 gap-y-2 text-sm text-foreground">
              <span>Android 7.0 or newer</span>
              <span aria-hidden="true" className="size-1 rounded-full bg-foreground/30" />
              <span>Apache 2.0 license</span>
            </div>
          </div>

          <div className="relative aspect-[16/10] w-full overflow-hidden rounded-[20px] bg-[#1e2e24] ring-1 ring-foreground/10 md:aspect-[21/10] lg:col-span-5 lg:col-start-8 lg:aspect-auto lg:h-[calc(100svh-192px)]">
            <div
              data-fx="grain-gradient"
              data-fx-seed="7"
              aria-hidden="true"
              className="absolute inset-0 opacity-25"
            />
            <Image
              src={asset("/screenshots/reader.jpg")}
              alt="Two-panel night comic page with a 1 / 24 page indicator"
              width={928}
              height={1310}
              priority
              sizes="(max-width: 1023px) 100vw, 40vw"
              className="absolute inset-0 h-full w-full object-cover object-[72%_38%] max-lg:object-[72%_55%]"
            />
            <div
              aria-hidden="true"
              className="pointer-events-none absolute inset-x-0 bottom-0 h-2/5 bg-gradient-to-t from-[#1e2e24] via-[#1e2e24]/55 to-transparent"
            />
            <div className="absolute bottom-3 left-3 sm:bottom-6 sm:left-6">
              <HeroLoopCard />
            </div>
          </div>
        </div>
      </div>
    </section>
  );
}
