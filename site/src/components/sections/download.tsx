import { Button } from "@/components/ui/button";
import { Reveal } from "@/components/reveal";
import { OBTAINIUM_URL, RELEASES_URL, REPO_URL } from "@/lib/asset";
import { ArrowRight } from "lucide-react";

const FORMATS = [
  ["CBZ", ".cbz, .zip"],
  ["CBR", ".cbr, .rar"],
  ["CB7", ".cb7, .7z"],
  ["CBT", ".cbt, .tar"],
] as const;

export function DownloadSection() {
  return (
    <section id="download" className="screen" style={{ "--h": 1, "--hm": 1 } as React.CSSProperties}>
      <div className="wrap">
        <Reveal>
          <p className="font-mono text-[11px] tracking-[0.18em] text-primary uppercase">
            Download
          </p>
          <h2 className="mt-3 font-heading text-[28px] leading-tight md:text-[48px]">
            Get Mori for Android
          </h2>
          <p className="mt-4 max-w-[56ch] text-base leading-relaxed text-foreground/80 md:text-lg">
            Grab the latest APK or App Bundle from GitHub Releases for your phone or tablet.
            Android 7.0 or newer. Or add Mori in Obtainium and it will watch for new releases.
          </p>
        </Reveal>

        <Reveal delay={80} className="mt-8 md:mt-12">
          <div className="grid gap-6 md:grid-cols-12 md:items-start">
            <div className="overflow-hidden rounded-3xl border border-border bg-card/60 md:col-span-6">
              <table className="w-full text-left text-[15px]">
                <caption className="sr-only">Supported comic formats and file extensions</caption>
                <thead>
                  <tr className="border-b border-border font-mono text-[11px] tracking-[0.14em] text-muted-foreground uppercase">
                    <th scope="col" className="px-5 py-4 font-medium">Format</th>
                    <th scope="col" className="px-5 py-4 font-medium">Extensions</th>
                  </tr>
                </thead>
                <tbody>
                  {FORMATS.map(([format, exts]) => (
                    <tr key={format} className="border-b border-border last:border-b-0">
                      <th scope="row" className="px-5 py-4 font-heading text-lg font-semibold">
                        {format}
                      </th>
                      <td className="px-5 py-4 font-mono text-sm text-foreground/80">{exts}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            <div className="flex flex-col gap-4 md:col-span-6">
              <div className="flex flex-col flex-wrap gap-3 sm:flex-row">
                <Button nativeButton={false} render={<a href={RELEASES_URL} />} className="m-press h-12 px-6 text-base">
                  Get the latest release
                  <ArrowRight className="transition-transform duration-150 group-hover/button:translate-x-0.5" />
                </Button>
                <Button
                  nativeButton={false} render={<a href={REPO_URL} />}
                  variant="outline"
                  className="m-press h-12 px-6 text-base"
                >
                  GitHub repository
                </Button>
              </div>
              <a
                href={OBTAINIUM_URL}
                className="m-press inline-flex w-fit items-center"
                aria-label="Get it on Obtainium"
              >
                {/* eslint-disable-next-line @next/next/no-img-element */}
                <img
                  src="https://raw.githubusercontent.com/ImranR98/Obtainium/main/assets/graphics/badge_obtainium.png"
                  alt="Get it on Obtainium"
                  height={80}
                  className="h-16 w-auto"
                />
              </a>
              <p className="max-w-[44ch] text-sm leading-relaxed text-muted-foreground">
                Mori hosts zero content — it only reads comic files you already own, and your
                files are never moved.
              </p>
            </div>
          </div>
        </Reveal>
      </div>
    </section>
  );
}
