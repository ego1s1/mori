import { PhoneFrame } from "@/components/phone-frame";
import { ScreenshotDialog } from "@/components/screenshot-dialog";
import { asset } from "@/lib/asset";
import { Reveal } from "@/components/reveal";

const SCREENS = [
  {
    title: "Library with comic covers, search and filter pills",
    description: "Mori library with covers, search and status filters",
    img: "/screenshots/library.jpg",
    ratio: "928 / 1520",
  },
  {
    title: "Comic page with a 1 / 24 page indicator",
    description: "Two-panel night comic page in the reader",
    img: "/screenshots/reader.jpg",
    ratio: "928 / 1310",
  },
  {
    title: "Book details with progress and a continue-reading button",
    description: "Book details: 68% read, continue reading, chapter list",
    img: "/screenshots/detail.jpg",
    ratio: "928 / 1119",
  },
];

export function ScreensSection() {
  return (
    <section id="screens" className="screen" style={{ "--h": 1, "--hm": 1 } as React.CSSProperties}>
      <div className="wrap">
        <Reveal className="flex flex-col gap-4 xl:flex-row xl:items-end xl:justify-between xl:gap-12">
          <h2 className="font-heading text-[28px] leading-tight md:text-[48px] xl:shrink-0">
            Library, reader and details screens
          </h2>
          <p className="max-w-[52ch] text-base leading-relaxed text-foreground/80 xl:max-w-[38ch] xl:pb-1 xl:text-right">
            The shelf, the reading screen and book details, rendered from the
            app&rsquo;s ASO set.
          </p>
        </Reveal>
        <div className="ground-ruled mt-8 flex min-h-0 flex-1 items-center justify-start gap-6 overflow-x-auto overscroll-x-contain py-2 [scrollbar-width:none] md:gap-8 [&::-webkit-scrollbar]:hidden">
          {SCREENS.map((screen, index) => (
            <Reveal key={screen.img} delay={index * 90} className="shrink-0">
              <ScreenshotDialog
                key={screen.img}
                title={screen.title}
                description={screen.description}
                imageSrc={asset(screen.img)}
              >
                <PhoneFrame
                  src={asset(screen.img)}
                  alt={screen.description}
                  className="w-[280px] md:w-[348px]"
                  style={{ aspectRatio: screen.ratio }}
                />
              </ScreenshotDialog>
            </Reveal>
          ))}
        </div>
      </div>
    </section>
  );
}
