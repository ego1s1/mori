import { PhoneFrame } from "@/components/phone-frame";
import { ScreenshotDialog } from "@/components/screenshot-dialog";
import { asset } from "@/lib/asset";
import { screenStyle } from "@/lib/screen-style";
import { Reveal } from "@/components/reveal";

const SCREENS = [
  {
    title: "Library with comic covers, search and filter pills",
    description: "Mori library with covers, search and status filters",
    img: "/screenshots/library.jpg",
    width: 928,
    height: 1520,
  },
  {
    title: "Comic page with a 1 / 24 page indicator",
    description: "Two-panel night comic page in the reader",
    img: "/screenshots/reader.jpg",
    width: 928,
    height: 1310,
  },
  {
    title: "Book details with progress and a continue-reading button",
    description: "Book details: 68% read, continue reading, chapter list",
    img: "/screenshots/detail.jpg",
    width: 928,
    height: 1119,
  },
] as const;

type Screen = (typeof SCREENS)[number];

export function ScreensSection() {
  return (
    <section id="screens" className="screen" style={screenStyle({ h: 1, hm: 2 })}>
      <div className="wrap">
        <Reveal className="flex flex-col gap-4 lg:flex-row lg:items-end lg:justify-between lg:gap-12">
          <h2 className="font-heading text-[28px] leading-tight md:text-[48px] lg:shrink-0">
            Library, reader and details screens
          </h2>
          <p className="max-w-[52ch] text-base leading-relaxed text-foreground lg:max-w-[38ch] lg:pb-1 lg:text-right">
            The shelf, the reading screen and book details, rendered from the
            app&rsquo;s ASO set.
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
