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
} from "lucide-react";
import { Tabs, TabsContent, TabsList, TabsTrigger } from "@/components/ui/tabs";
import { PhoneFrame } from "@/components/phone-frame";
import { asset } from "@/lib/asset";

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
    ratio: "928 / 1465",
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
    ratio: "928 / 974",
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
    ratio: "928 / 1520",
    alt: "Mori library with covers, search, filter pills and the floating navigation pill",
  },
];

export function TabsTour() {
  return (
    <Tabs defaultValue="stats" className="flex min-h-0 flex-1 flex-col">
      <TabsList className="mb-6 flex self-start gap-1 bg-transparent p-0 md:mb-8">
        {PANELS.map((panel) => (
          <TabsTrigger
            key={panel.value}
            value={panel.value}
            className="m-press h-11 min-h-[44px] flex-none rounded-full px-4 text-sm text-muted-foreground data-active:bg-primary data-active:text-primary-foreground"
          >
            {panel.label}
          </TabsTrigger>
        ))}
      </TabsList>
      {PANELS.map((panel, index) => (
        <TabsContent
          key={panel.value}
          value={panel.value}
          className="flex min-h-0 flex-col gap-8 md:grid md:grid-cols-12 md:items-start md:gap-6"
        >
          <div className="flex flex-col md:col-span-5 md:justify-center">
            <h3 className="font-heading text-[30px] leading-[1.08] md:text-[40px]">
              {panel.title}
            </h3>
            <p className="mt-4 max-w-[52ch] text-base leading-relaxed text-foreground/80">
              {panel.body}
            </p>
            <ul className="mt-6 hidden divide-y divide-border border-y border-border md:mt-8 md:grid">
              {panel.mechanisms.map(({ Icon, title, detail }) => (
                <li key={title} className="flex items-start gap-4 py-4">
                  <span className="mt-1 grid size-10 shrink-0 place-items-center rounded-xl bg-primary/10 text-primary ring-1 ring-primary/20">
                    <Icon className="size-4" aria-hidden="true" />
                  </span>
                  <span className="min-w-0">
                    <span className="block text-sm font-medium text-foreground">{title}</span>
                    <span className="mt-1 block text-sm leading-relaxed text-foreground/70">
                      {detail}
                    </span>
                  </span>
                </li>
              ))}
            </ul>
          </div>
          <div className="relative flex min-h-[300px] items-center justify-center overflow-hidden rounded-3xl border border-border bg-card/40 p-4 md:min-h-[420px] md:flex-1 md:col-span-6 md:col-start-7 md:p-6">
            <div aria-hidden="true" className="ground-ruled absolute inset-0 opacity-70" />
            <div
              aria-hidden="true"
              className="absolute inset-0 bg-[radial-gradient(60%_55%_at_50%_38%,rgba(201,184,245,0.16),transparent_70%)]"
            />
            <span aria-hidden="true" className="absolute top-4 left-6 h-px w-8 bg-primary/60" />
            <span
              aria-hidden="true"
              className="absolute top-4 right-6 font-mono text-[10px] tracking-[0.2em] text-muted-foreground"
            >
              0{index + 1}
            </span>
            <PhoneFrame
              src={asset(panel.img)}
              alt={panel.alt}
              className="relative w-[170px] max-w-full md:w-[205px]"
              style={{ aspectRatio: panel.ratio }}
            />
          </div>
        </TabsContent>
      ))}
    </Tabs>
  );
}
