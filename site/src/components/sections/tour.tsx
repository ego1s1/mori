import { TabsTour } from "@/components/tabs-tour";
import { Reveal } from "@/components/reveal";
import { screenStyle } from "@/lib/screen-style";

export function TourSection() {
  return (
    <section id="reader" className="screen" style={screenStyle({ h: 1, hm: 1 })}>
      <div className="wrap">
        <div className="mb-6 md:mb-8">
          <p className="font-mono text-[13px] text-primary">Inside the reader</p>
          <h2 className="mt-3 font-heading text-[28px] leading-tight md:text-[48px]">
            Stats, themes and interface
          </h2>
        </div>
        <Reveal className="flex min-h-0 flex-1 flex-col">
          <TabsTour />
        </Reveal>
      </div>
    </section>
  );
}
