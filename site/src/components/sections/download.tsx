import Image from "next/image";
import { Button } from "@/components/ui/button";
import { Reveal } from "@/components/reveal";
import { OBTAINIUM_URL, RELEASES_URL, REPO_URL } from "@/lib/asset";
import { screenStyle } from "@/lib/screen-style";
import { ArrowRight } from "lucide-react";

const FORMATS = [
  ["CBZ", ".cbz, .zip"],
  ["CBR", ".cbr, .rar"],
  ["CB7", ".cb7, .7z"],
  ["CBT", ".cbt, .tar"],
] as const;

type FormatRow = (typeof FORMATS)[number];

const OBTAINIUM_BADGE = {
  src: "https://raw.githubusercontent.com/ImranR98/Obtainium/main/assets/graphics/badge_obtainium.png",
  width: 646,
  height: 250,
} as const;

export function DownloadSection() {
  return (
    <section id="download" className="screen" style={screenStyle({ h: 1, hm: 1 })}>
      <div className="wrap">
        <Reveal>
          <p className="font-mono text-[13px] text-primary">Download</p>
          <h2 className="mt-3 font-heading text-[28px] leading-tight md:text-[48px]">
            Get Mori for Android
          </h2>
          <p className="mt-4 max-w-[56ch] text-base leading-relaxed text-foreground md:text-lg">
            Grab the latest APK or App Bundle from GitHub Releases for your phone or tablet.
            Android 7.0 or newer. Or add Mori in Obtainium and it will watch for new releases.
          </p>
        </Reveal>

        <Reveal delay={80} className="mt-6 md:mt-12">
          <div className="grid gap-6 md:grid-cols-12 md:items-start">
            <div className="overflow-hidden rounded-3xl border border-border bg-card/60 md:col-span-7">
              <table className="w-full text-left text-[15px]">
                <caption className="sr-only">Supported comic formats and file extensions</caption>
                <thead>
                  <tr className="border-b border-border font-mono text-[13px] text-foreground">
                    <th scope="col" className="px-4 py-3 font-medium sm:px-5 sm:py-4">Format</th>
                    <th scope="col" className="px-4 py-3 font-medium sm:px-5 sm:py-4">Extensions</th>
                  </tr>
                </thead>
                <tbody>
                  {FORMATS.map(([format, exts]: FormatRow) => (
                    <tr key={format} className="border-b border-border last:border-b-0">
                      <th scope="row" className="px-4 py-3 font-heading text-lg font-semibold sm:px-5 sm:py-4">
                        {format}
                      </th>
                      <td className="px-4 py-3 font-mono text-sm text-foreground sm:px-5 sm:py-4">{exts}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            <div className="flex flex-col gap-4 md:col-span-5">
              <div className="flex flex-col flex-wrap gap-3 sm:flex-row">
                <Button nativeButton={false} render={<a href={RELEASES_URL} />} className="m-press h-12 w-full px-6 text-base sm:w-auto">
                  Get the latest release
                  <ArrowRight className="transition-transform duration-150 group-hover/button:translate-x-0.5" />
                </Button>
                <Button
                  nativeButton={false} render={<a href={REPO_URL} />}
                  variant="outline"
                  className="m-press h-12 w-full px-6 text-base sm:w-auto"
                >
                  GitHub repository
                </Button>
              </div>
              <a
                href={OBTAINIUM_URL}
                className="m-press inline-flex min-h-[44px] w-fit items-center rounded-lg focus-visible:ring-2 focus-visible:ring-ring"
                aria-label="Get it on Obtainium"
              >
                <Image
                  src={OBTAINIUM_BADGE.src}
                  alt="Get it on Obtainium"
                  width={OBTAINIUM_BADGE.width}
                  height={OBTAINIUM_BADGE.height}
                  unoptimized
                  className="h-16 w-auto"
                />
              </a>
              <p className="max-w-[44ch] text-sm leading-relaxed text-foreground">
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
