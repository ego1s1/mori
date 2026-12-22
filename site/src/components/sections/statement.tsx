import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { WordHighlight } from "@/components/word-highlight";
import { Reveal } from "@/components/reveal";
import { screenStyle } from "@/lib/screen-style";
import { ChartColumn, Scale, WifiOff, type LucideIcon } from "lucide-react";

const FACTS = [
  {
    index: "01",
    title: "Works fully offline",
    body: "Runs with no account and no network. Books, progress and stats stay on the device.",
    spec: [
      ["Storage", "On device"],
      ["Network", "Not needed"],
    ],
    Icon: WifiOff,
  },
  {
    index: "02",
    title: "Apache 2.0, open source",
    body: "Source on GitHub under Apache 2.0. Nothing is uploaded or tracked.",
    spec: [
      ["License", "Apache 2.0"],
      ["Tracking", "None"],
    ],
    Icon: Scale,
  },
  {
    index: "03",
    title: "Reading time, charted",
    body: "Totals, a 7-day / 30-day / yearly chart, day streaks and most-read books.",
    spec: [
      ["Chart", "7D · 30D · 1Y"],
      ["Streaks", "Day counts"],
    ],
    Icon: ChartColumn,
  },
] as const;

type Fact = (typeof FACTS)[number];
type FactSpecRow = Fact["spec"][number];
type FactIcon = Fact["Icon"] & LucideIcon;

export function StatementSection() {
  return (
    <section className="screen statement" data-moment="word-highlight" style={screenStyle({ h: 1 })}>
      <div className="wrap">
        <Reveal className="flex items-end gap-6">
          <h2 className="font-heading text-[28px] leading-tight md:text-[48px] lg:text-[56px]">
            Offline reading with no account
          </h2>
          <span aria-hidden="true" className="mb-2 hidden h-px flex-1 bg-border md:block" />
        </Reveal>

        <Reveal className="mt-6 md:mt-10">
          <WordHighlight
            strong="offline"
            text="No account, no network. Mori works offline, and your comics and reading data stay on your device."
          />
        </Reveal>

        <div className="mt-8 grid gap-4 md:mt-10 md:grid-cols-3 md:gap-6 lg:mt-12">
          {FACTS.map((fact: Fact) => {
            const FactGlyph: FactIcon = fact.Icon;
            return (
              <Reveal key={fact.title} className="h-full">
                <Card className="card m-lift h-full [--card-spacing:--spacing(5)] md:[--card-spacing:max(1.25rem,calc(100svh_*_0.028))] lg:[--card-spacing:--spacing(8)]">
                  <CardHeader className="gap-3 md:gap-4">
                    <div className="flex items-start justify-between gap-4">
                      <span className="grid size-10 shrink-0 place-items-center rounded-xl bg-primary/10 text-primary ring-1 ring-primary/20 md:size-12">
                        <FactGlyph className="size-5" aria-hidden="true" />
                      </span>
                      <span className="font-mono text-[13px] leading-none text-foreground">
                        {fact.index}
                      </span>
                    </div>
                    <CardTitle className="font-heading text-[28px] leading-snug text-balance">
                      {fact.title}
                    </CardTitle>
                    <p className="text-pretty text-[17px] leading-[1.7] text-foreground">
                      {fact.body}
                    </p>
                  </CardHeader>
                  <CardContent className="pt-8 md:mt-auto md:pt-10 lg:pt-12">
                    <dl className="grid gap-2.5 border-t border-border pt-5 font-mono text-[14px]">
                      {fact.spec.map(([label, value]: FactSpecRow) => (
                        <div key={label} className="flex items-baseline justify-between gap-4">
                          <dt className="text-foreground">{label}</dt>
                          <dd className="text-foreground">{value}</dd>
                        </div>
                      ))}
                    </dl>
                  </CardContent>
                </Card>
              </Reveal>
            );
          })}
        </div>
      </div>
    </section>
  );
}
