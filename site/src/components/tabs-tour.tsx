"use client";

import {
  BookOpen,
  ChartColumn,
  Flame,
  Layers,
  Paintbrush,
  Palette,
  SlidersHorizontal,
  Sun,
  type LucideIcon,
} from "lucide-react";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { PhoneFrame } from "@/components/phone-frame";
import { asset } from "@/lib/asset";

/**
 * Phone size per panel: width-driven on mobile (section grows), then
 * height-driven so the frame follows its screenshot ratio — the panel
 * cannot letterbox or crop, and at desktop all three panels share one
 * height. The appear frame is width-driven (see FRAME_SQUARE_*).
 * md heights keep each frame inside the 5-column panel at 768px.
 */
const FRAME_MD = "w-[min(58vw,212px)] md:w-auto";
const FRAME_LG = "lg:h-[320px] xl:h-[428px]";
// The short appear shot is nearly square: at md it is width-driven (a fixed
// height would outgrow the panel column and paint a letterbox void). At lg
// its height is the width-driven one (407px wide -> 428 tall at the ratio).
const FRAME_SQUARE_MD = "md:h-auto md:w-[228px]";
const FRAME_SQUARE_LG = "lg:h-auto lg:w-[min(100%-8px,407px)] xl:h-auto";

const PANELS = [
  {
    value: "stats",
    label: "Stats",
    title: "Reading time, charted",
    body: "Totals for time, pages and finishes, with a 7-day, 30-day and yearly activity chart.",
    mechanisms: [
      { Icon: ChartColumn, title: "Activity chart", detail: "7D, 30D and yearly views." },
      { Icon: Flame, title: "Day streaks", detail: "Longest streak, kept on device." },
      { Icon: BookOpen, title: "Most-read books", detail: "Tap one to read it again." },
    ],
    img: "/screenshots/stats.jpg",
    width: 928,
    height: 1465,
    frameHeight: "md:h-[318px]",
    alt: "Stats screen with 12h 40m reading time, 86 segments read, 14 books finished and a 7-day activity chart",
  },
  {
    value: "themes",
    label: "Themes",
    title: "Tuned to your eyes",
    body: "Wallpaper colour or a picked palette, reader brightness, and display filters for the page.",
    mechanisms: [
      { Icon: Palette, title: "Colour themes", detail: "Dynamic colour or presets." },
      { Icon: Sun, title: "Reader brightness", detail: "Set independently of the system." },
      { Icon: SlidersHorizontal, title: "Display filters", detail: "None, grayscale, sepia, e-ink." },
    ],
    img: "/screenshots/appear.jpg",
    width: 928,
    height: 974,
    frameHeight: FRAME_SQUARE_MD,
    frameHeightLg: FRAME_SQUARE_LG,
    alt: "Appearance settings with colour theme swatches, brightness slider, display filter chips and expressive motion toggle",
  },
  {
    value: "interface",
    label: "Interface",
    title: "Adapts colour, navigation and layout",
    body: "Built with Jetpack Compose and Material 3 Expressive, for phones and tablets.",
    mechanisms: [
      { Icon: Paintbrush, title: "Wallpaper colour", detail: "Your wallpaper sets the palette." },
      { Icon: Layers, title: "Floating pill", detail: "Navigation sits in one pill." },
      { Icon: BookOpen, title: "Phone to tablet", detail: "Layouts adapt to the screen." },
    ],
    img: "/screenshots/library.jpg",
    width: 928,
    height: 1520,
    frameHeight: "md:h-[318px]",
    alt: "Mori library with covers, search, filter pills and the floating navigation pill",
  },
] as const;

/** Discriminated by the literal tab `value`; mechanisms keep their icon type. */
type Panel = (typeof PANELS)[number];
type PanelMechanism = Panel["mechanisms"][number];
type MechanismIcon = PanelMechanism["Icon"] & LucideIcon;

export function TabsTour() {
  return (
    <Tabs defaultValue="stats" className="flex min-h-0 flex-1 flex-col">
      <TabsList className="mb-6 flex flex-wrap self-start gap-2 bg-transparent p-0 md:mb-8">
        {PANELS.map((panel: Panel) => (
          <TabsTrigger
            key={panel.value}
            value={panel.value}
            aria-label={panel.label}
            className="m-press h-11 min-h-[44px] flex-none rounded-full px-5 text-sm text-foreground data-active:bg-primary data-active:text-primary-foreground"
          >
            {panel.label}
          </TabsTrigger>
        ))}
      </TabsList>
      {PANELS.map((panel: Panel, index: number) => (
        <TabsContent
          key={panel.value}
          value={panel.value}
          className="flex min-h-0 flex-col gap-6 md:grid md:grid-cols-12 md:items-start md:gap-6"
        >
          <div className="flex flex-col md:col-span-6">
            <h3 className="font-heading text-[24px] leading-[1.08] md:text-[32px]">
              {panel.title}
            </h3>
            <p className="mt-4 max-w-[52ch] text-base leading-relaxed text-foreground">
              {panel.body}
            </p>
            <ul className="mt-6 grid divide-y divide-border border-y border-border md:mt-8">
              {panel.mechanisms.map(({ Icon, title, detail }: PanelMechanism) => {
                const MechanismGlyph: MechanismIcon = Icon;
                return (
                  <li key={title} className="flex items-start gap-3 py-3 md:gap-4 md:py-4">
                    <span className="mt-1 grid size-9 shrink-0 place-items-center rounded-xl bg-primary/10 text-primary ring-1 ring-primary/20 md:size-10">
                      <MechanismGlyph className="size-4" aria-hidden="true" />
                    </span>
                    <span className="min-w-0">
                      <span className="block text-sm font-medium text-foreground">{title}</span>
                      <span className="mt-1 block text-sm leading-relaxed text-foreground">
                        {detail}
                      </span>
                    </span>
                  </li>
                );
              })}
            </ul>
          </div>
          <div className="relative flex items-center justify-center rounded-3xl border border-border bg-card/40 p-4 md:col-span-5 md:col-start-8 md:py-6">
            <div aria-hidden="true" className="ground-ruled absolute inset-0 rounded-3xl opacity-70" />
            <div
              aria-hidden="true"
              className="absolute inset-0 rounded-3xl bg-[radial-gradient(60%_55%_at_50%_38%,rgba(46,91,62,0.18),transparent_70%)]"
            />
            <span aria-hidden="true" className="absolute top-4 left-6 h-px w-8 bg-primary/60" />
            <span
              aria-hidden="true"
              className="absolute top-4 right-6 font-mono text-[13px] text-foreground"
            >
              {String(index + 1).padStart(2, "0")}
            </span>
            <PhoneFrame
              src={asset(panel.img)}
              alt={panel.alt}
              width={panel.width}
              height={panel.height}
              className={`${FRAME_MD} ${panel.frameHeight} ${"frameHeightLg" in panel ? panel.frameHeightLg : FRAME_LG}`}
            />
          </div>
        </TabsContent>
      ))}
    </Tabs>
  );
}
