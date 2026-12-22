import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { HeroLoopCard } from "@/components/hero-loop-card";
import { asset, RELEASES_URL } from "@/lib/asset";
import { ScrollAnchor } from "@/components/scroll-anchor";
import { ArrowRight, ChartColumn, Shapes, WifiOff } from "lucide-react";

const FEATURES = [
  { label: "Works fully offline", Icon: WifiOff },
  { label: "CBZ · CBR · CB7 · CBT", Icon: Shapes },
  { label: "Reading stats & streaks", Icon: ChartColumn },
];

export function HeroSection() {
  return (
    <section className="screen" style={{ "--h": 1, "--hm": 1 } as React.CSSProperties}>
      <div className="wrap">
        <div
          className="grid flex-1 content-between gap-6 lg:grid-cols-12 lg:content-stretch"
          data-enter
        >
          <div className="flex flex-col lg:col-span-7 lg:h-full lg:justify-between">
            <div>
              <Badge variant="secondary" className="h-6 gap-2 px-3 text-[13px]">
                <span aria-hidden="true" className="size-1.5 rounded-full bg-primary" />
                Version 0.6.0
              </Badge>
              <h1 className="mt-6 font-heading text-[44px] leading-[0.98] tracking-[-0.02em] text-balance md:text-[64px] lg:text-[clamp(64px,7.2vw,118px)]">
                Comic reader for <span className="text-primary italic">Android</span> phones
              </h1>
            </div>

            <div className="mt-6 lg:mt-0">
              <p className="max-w-[46ch] text-base leading-relaxed text-foreground/85 md:text-[18px] lg:text-[20px]">
                Point Mori at a folder. It reads your CBZ, CBR, CB7 and CBT comics
                where they sit, and keeps your shelf on your device.
              </p>
              <ul className="mt-5 flex flex-wrap gap-x-4 gap-y-2 text-sm text-foreground/85 lg:mt-6 lg:grid lg:gap-3 lg:text-[15px]">
                {FEATURES.map(({ label, Icon }) => (
                  <li
                    key={label}
                    className="flex items-center gap-3 text-[15px] text-foreground/85"
                  >
                    <Icon className="size-4 text-primary" aria-hidden="true" />
                    {label}
                  </li>
                ))}
              </ul>
              <div className="mt-6 flex flex-col flex-wrap gap-3 sm:flex-row">
                <Button nativeButton={false} render={<a href={RELEASES_URL} />} className="m-press h-12 px-6 text-base">
                  Download the APK
                  <ArrowRight className="transition-transform duration-150 group-hover/button:translate-x-0.5" />
                </Button>
                <Button
                  nativeButton={false} render={<ScrollAnchor href="#screens" />}
                  variant="outline"
                  className="m-press h-12 px-6 text-base"
                >
                  See screenshots
                </Button>
              </div>
            </div>

            <div className="mt-6 flex flex-wrap items-center gap-x-3 gap-y-2 text-sm text-muted-foreground lg:mt-0">
              <span>Android 7.0 or newer</span>
              <span aria-hidden="true" className="size-1 rounded-full bg-border" />
              <span>Apache 2.0 license</span>
            </div>
          </div>

          <div className="relative h-[190px] overflow-hidden rounded-[20px] bg-[#1d1a29] ring-1 ring-foreground/10 sm:h-[260px] md:h-[280px] lg:col-span-5 lg:col-start-8 lg:h-auto">
            <div
              data-fx="grain-gradient"
              data-fx-seed="7"
              aria-hidden="true"
              className="absolute inset-0 opacity-35"
            />
            <div className="absolute top-[6%] left-[8%] h-[94%] w-[96%] overflow-hidden rounded-t-xl ring-1 ring-foreground/20">
              <img
                src={asset("/screenshots/reader.jpg")}
                alt="Two-panel night comic page with a 1 / 24 page indicator"
                width={440}
                height={1310}
                className="h-full w-full object-cover object-top"
              />
            </div>
            <div
              aria-hidden="true"
              className="pointer-events-none absolute inset-x-0 bottom-0 h-2/5 bg-gradient-to-t from-[#16131f] via-[#16131f]/60 to-transparent"
            />
            <div className="absolute bottom-6 left-[8%] max-md:origin-bottom-left max-md:scale-90">
              <HeroLoopCard />
            </div>
          </div>
        </div>
      </div>
    </section>
  );
}
