import { Button } from "@/components/ui/button";
import { Separator } from "@/components/ui/separator";
import { BrandMark } from "@/components/brand-mark";
import { Reveal } from "@/components/reveal";
import { RELEASES_URL, REPO_URL } from "@/lib/asset";
import { screenStyle } from "@/lib/screen-style";
import { ArrowRight } from "lucide-react";

const FACTS = [
  "Android 7.0 or newer",
  "Open source under Apache 2.0",
  "Works offline with no account",
] as const;

type Fact = (typeof FACTS)[number];

export function SiteFooter() {
  return (
    <footer className="screen border-t border-border" style={screenStyle({ h: 1, hm: 1 })}>
      <div className="wrap">
        <Reveal>
          <div className="flex flex-wrap items-end justify-between gap-6">
            <div>
              <h2 className="font-heading text-[36px] leading-[1.05] md:text-[56px]">
                Read in place
              </h2>
              <p className="mt-3 max-w-[52ch] text-base leading-relaxed text-foreground md:text-lg">
                Download the APK and start reading.
              </p>
            </div>
            <Button
              nativeButton={false}
              render={<a href={RELEASES_URL} />}
              className="m-press h-12 w-full px-8 text-base sm:w-auto md:text-lg"
            >
              Download the APK
              <ArrowRight className="transition-transform duration-150 motion-reduce:transition-none group-hover/button:translate-x-0.5" />
            </Button>
          </div>
        </Reveal>

        <Reveal className="mt-10 md:mt-16">
          <p
            aria-hidden="true"
            className="font-heading text-[clamp(72px,13vw,184px)] leading-[0.95] tracking-[-0.02em] text-foreground select-none"
          >
            Mori
          </p>
        </Reveal>

        <Reveal delay={80} className="mt-10 md:mt-16">
          <ul className="grid gap-2 border-t border-border pt-6 text-base leading-relaxed text-foreground md:grid-cols-3 md:gap-0 md:divide-x md:divide-border">
            {FACTS.map((fact: Fact) => (
              <li key={fact} className="md:px-6 md:first:pl-0 md:last:pr-0">
                {fact}
              </li>
            ))}
          </ul>
        </Reveal>

        <Reveal delay={120} className="mt-auto pt-10">
          <Separator className="bg-primary/25" />
          <div className="mt-4 flex flex-col gap-2 md:flex-row md:items-center md:justify-between md:gap-6">
            <p className="flex items-center gap-3 text-sm text-foreground">
              <BrandMark className="size-6 shrink-0" />
              Created by Priyanshu Sharma, 2026
            </p>
            <nav className="flex gap-6" aria-label="Project links">
              <a
                href={REPO_URL}
                className="inline-flex min-h-[44px] items-center text-sm text-foreground hover:text-foreground"
              >
                <span className="m-link">GitHub repository</span>
              </a>
              <a
                href={RELEASES_URL}
                className="inline-flex min-h-[44px] items-center text-sm text-foreground hover:text-foreground"
              >
                <span className="m-link">Releases</span>
              </a>
            </nav>
            <p className="text-[13px] text-foreground">
              Screens rendered from the app&rsquo;s ASO set.
            </p>
          </div>
        </Reveal>
      </div>
    </footer>
  );
}
