import { TabsTour } from "@/components/tabs-tour";
import { Reveal } from "@/components/reveal";

export function TourSection() {
  return (
    <section id="reader" className="screen" style={{ "--h": 1, "--hm": 1 } as React.CSSProperties}>
      <div className="wrap">
        <div className="mb-6 md:mb-8">
          <p className="font-mono text-[11px] tracking-[0.18em] text-primary uppercase">
            Inside the reader
          </p>
          <h2 className="mt-3 font-heading text-[28px] leading-tight md:text-[48px]">
            Stats, themes and interface
          </h2>
        </div>
        <Reveal delay={80} className="flex min-h-0 flex-1 flex-col">
          <TabsTour />
        </Reveal>
      </div>
    </section>
  );
}
