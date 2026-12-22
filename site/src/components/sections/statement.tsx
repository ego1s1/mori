import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { WordHighlight } from "@/components/word-highlight";
import { Reveal } from "@/components/reveal";
import { ChartColumn, Scale, WifiOff } from "lucide-react";

const FACTS = [
  {
    index: "01",
    title: "Works fully offline",
    body: "No account, no network. Books, progress and stats stay on the device.",
    spec: [
      ["Storage", "On device"],
      ["Network", "Not needed"],
    ] as const,
    Icon: WifiOff,
  },
  {
    index: "02",
    title: "Apache 2.0, open source",
    body: "Source on GitHub under Apache 2.0. Nothing is uploaded or tracked.",
    spec: [
      ["License", "Apache 2.0"],
      ["Tracking", "None"],
    ] as const,
    Icon: Scale,
  },
  {
    index: "03",
    title: "Reading time, charted",
    body: "Totals, a 7-day / 30-day / yearly chart, day streaks and most-read books.",
    spec: [
      ["Chart", "7D · 30D · 1Y"],
      ["Streaks", "Day counts"],
    ] as const,
    Icon: ChartColumn,
  },
];

export function StatementSection() {
  return (
    <section className="screen" style={{ "--h": 1, "--hm": 1 } as React.CSSProperties}>
      <div className="wrap">
        <Reveal className="flex items-end gap-6">
          <h2 className="font-heading text-[28px] leading-tight md:text-[48px]">
            Offline reading with no account
          </h2>
          <span aria-hidden="true" className="mb-2 hidden h-px flex-1 bg-border md:block" />
        </Reveal>

        <Reveal delay={80} className="mt-6 md:mt-12">
          <WordHighlight
            strong="offline"
            text="No account, no network. Mori works offline, and your comics and reading data stay on your device."
          />
        </Reveal>

        <div className="mt-6 grid gap-3 md:mt-12 md:min-h-0 md:flex-1 md:auto-rows-fr md:gap-6 md:grid-cols-3">
          {FACTS.map((fact, index) => (
            <Reveal key={fact.title} delay={index * 90} className="h-full">
              <Card className="m-lift h-full [--card-spacing:--spacing(4)] md:[--card-spacing:--spacing(6)]">
                <CardHeader className="gap-2 md:gap-4">
                  <div className="flex items-start justify-between gap-4">
                    <span className="grid size-9 shrink-0 place-items-center rounded-xl bg-primary/10 text-primary ring-1 ring-primary/20 md:size-12">
                      <fact.Icon className="size-5" aria-hidden="true" />
                    </span>
                    <span className="font-mono text-[11px] leading-none tracking-[0.18em] text-muted-foreground/70">
                      {fact.index}
                    </span>
                  </div>
                  <CardTitle className="font-heading text-[22px] leading-snug text-balance">
                    {fact.title}
                  </CardTitle>
                  <p className="text-pretty text-[15px] leading-relaxed text-foreground/80">
                    {fact.body}
                  </p>
                </CardHeader>
                <CardContent className="mt-auto max-md:hidden">
                  <dl className="grid gap-2 border-t border-border pt-4 font-mono text-[11px]">
                    {fact.spec.map(([label, value]) => (
                      <div key={label} className="flex items-baseline justify-between gap-4">
                        <dt className="tracking-[0.12em] text-muted-foreground/70 uppercase">
                          {label}
                        </dt>
                        <dd className="text-foreground/85">{value}</dd>
                      </div>
                    ))}
                  </dl>
                </CardContent>
              </Card>
            </Reveal>
          ))}
        </div>
      </div>
    </section>
  );
}
