import { Button } from "@/components/ui/button";
import { Separator } from "@/components/ui/separator";
import { Reveal } from "@/components/reveal";
import { RELEASES_URL, REPO_URL } from "@/lib/asset";
import { ArrowRight } from "lucide-react";

const FACTS = [
  "Android 7.0 or newer",
  "Open source under Apache 2.0",
  "Works offline with no account",
];

export function SiteFooter() {
  return (
    <footer className="border-t border-border">
      <div className="wrap flex flex-col py-12 md:py-16">
        <Reveal>
          <div className="flex flex-wrap items-end justify-between gap-6">
            <div>
              <h2 className="font-heading text-[32px] leading-[1.05] md:text-[48px]">
                Read in place
              </h2>
              <p className="mt-3 max-w-[52ch] text-base leading-relaxed text-foreground/85 md:text-lg">
                Download the APK and start reading.
              </p>
            </div>
            <Button
              nativeButton={false}
              render={<a href={RELEASES_URL} />}
              className="m-press h-12 px-6 text-base"
            >
              Download the APK
              <ArrowRight className="transition-transform duration-150 motion-reduce:transition-none group-hover/button:translate-x-0.5" />
            </Button>
          </div>
        </Reveal>

        <Reveal delay={80}>
          <ul className="mt-10 grid gap-1 border-t border-border pt-6 text-base leading-relaxed text-foreground/80 md:grid-cols-3 md:gap-0 md:divide-x md:divide-border">
            {FACTS.map((fact) => (
              <li key={fact} className="md:px-6 md:first:pl-0 md:last:pr-0">
                {fact}
              </li>
            ))}
          </ul>
        </Reveal>

        <Reveal delay={120}>
          <Separator className="mt-8 bg-primary/25" />
          <div className="mt-4 flex flex-col gap-1 md:flex-row md:items-center md:justify-between md:gap-6">
            <p className="text-sm text-muted-foreground">Created by Priyanshu Sharma, 2026</p>
            <nav className="flex gap-6" aria-label="Project links">
              <a
                href={REPO_URL}
                className="inline-flex min-h-[44px] items-center text-sm text-foreground/80 hover:text-foreground"
              >
                <span className="m-link">GitHub repository</span>
              </a>
              <a
                href={RELEASES_URL}
                className="inline-flex min-h-[44px] items-center text-sm text-foreground/80 hover:text-foreground"
              >
                <span className="m-link">Releases</span>
              </a>
            </nav>
            <p className="text-[13px] text-muted-foreground">
              Screens rendered from the app&rsquo;s ASO set.
            </p>
          </div>
        </Reveal>
      </div>
    </footer>
  );
}
