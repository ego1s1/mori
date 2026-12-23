import { PhoneFrame } from "@/components/phone-frame";
import { ScreenshotDialog } from "@/components/screenshot-dialog";
import { asset } from "@/lib/asset";
import { screenStyle } from "@/lib/screen-style";
import { Reveal } from "@/components/reveal";

/**
 * Real app screenshots (source: senpai's phone captures, trimmed of the
 * system status bar / home indicator by the site prep task). Pages is
 * the reader's page-thumbnail sheet. Detail (old ASO crop of a screen no
 * longer shipped) is retired — See PLAN.md.
 */
const SCREENS = [
  {
    title: "Library",
    description: "Mori library with comic covers, search, filter pills and the floating navigation pill",
    img: "/screenshots/library.jpg",
    width: 912,
    height: 1798,
  },
  {
    title: "Reader",
    description: "Comic page in the reader, page 5 of 21, with page navigation and reader tools",
    img: "/screenshots/reader.jpg",
    width: 912,
    height: 1798,
  },
  {
    title: "Pages",
    description: "Pages sheet with page thumbnails, page 5 of 21 selected",
    img: "/screenshots/pages.jpg",
    width: 912,
    height: 1818,
  },
] as const;

type Screen = (typeof SCREENS)[number];

export interface ScreensSectionProps {
  /** Override the section heading. */
  heading?: string;
}

export function ScreensSection({ heading = "Library, reader and pages screens" }: ScreensSectionProps) {
  return (
    <section id="screens" className="screen" style={screenStyle({ h: 1, hm: 2 })}>
      <div className="wrap">
        <Reveal className="flex flex-col gap-4 lg:flex-row lg:items-end lg:justify-between lg:gap-12">
          <h2 className="font-heading text-[28px] leading-tight md:text-[48px] lg:shrink-0">
            {heading}
          </h2>
          <p className="max-w-[52ch] text-base leading-relaxed text-foreground lg:max-w-[38ch] lg:pb-1 lg:text-right">
            The shelf, the reading screen and the page picker, captured from
            the running app.
          </p>
        </Reveal>
        <div className="ground-ruled mt-6 grid min-h-0 flex-1 grid-cols-1 items-start justify-items-center gap-6 py-2 sm:grid-cols-3 sm:gap-6 lg:mt-8">
          {SCREENS.map((screen: Screen) => (
            <Reveal
              key={screen.img}
              className="w-full max-w-[240px] min-[400px]:max-w-[300px] sm:max-w-[348px] lg:max-w-[300px] xl:max-w-[348px]"
            >
              <ScreenshotDialog
                title={screen.title}
                description={screen.description}
                imageSrc={asset(screen.img)}
                width={screen.width}
                height={screen.height}
              >
                <PhoneFrame
                  src={asset(screen.img)}
                  alt={screen.description}
                  width={screen.width}
                  height={screen.height}
                  className="w-full"
                />
              </ScreenshotDialog>
            </Reveal>
          ))}
        </div>
      </div>
    </section>
  );
}
