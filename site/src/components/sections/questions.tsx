import {
  Accordion,
  AccordionContent,
  AccordionItem,
  AccordionTrigger,
} from "@/components/ui/accordion";
import { PhoneFrame } from "@/components/phone-frame";
import { ScreenshotDialog } from "@/components/screenshot-dialog";
import { ArrowRight } from "lucide-react";
import { asset, RELEASES_URL } from "@/lib/asset";
import { screenStyle } from "@/lib/screen-style";
import { Reveal } from "@/components/reveal";

const QUESTIONS = [
  {
    value: "account",
    q: "Does it need an account or a network?",
    a: "No account is needed. Mori works fully offline, and your reading data stays on your device.",
  },
  {
    value: "copy",
    q: "Does Mori copy my comics?",
    a: "No. It links folders you choose and reads CBZ, CBR, CB7 and CBT files in place — nothing is ever moved or duplicated.",
  },
  {
    value: "formats",
    q: "Which comic formats does it read?",
    a: "CBZ (.cbz, .zip), CBR (.cbr, .rar), CB7 (.cb7, .7z) and CBT (.cbt, .tar).",
  },
  {
    value: "android",
    q: "Which Android versions does it run on?",
    a: "Android 7.0 or newer. The current release is version 0.6.0, and it is still in active development, so expect the occasional rough edge.",
  },
] as const;

type Question = (typeof QUESTIONS)[number];

/**
 * Reader phone width. The wrapper div is the sized box (the dialog trigger
 * stretches to its parent, so sizing lives here, as in screens.tsx); the
 * frame follows the 928x1310 ratio from this width, no letterbox void.
 */
const READER_WIDTH_CLASS =
  "w-[min(62vw,240px)] md:w-[min(240px,calc(100%-8px))] lg:w-[270px] xl:w-[333px]";

const READER_WIDTH = 928;
const READER_HEIGHT = 1310;

export function QuestionsSection() {
  return (
    <section id="questions" className="screen" style={screenStyle({ h: 1, hm: 1 })}>
      <div className="wrap">
        <div className="grid flex-1 items-start gap-8 md:grid-cols-12 md:gap-6">
          <Reveal className="flex flex-col md:col-span-6">
            <div>
              <h2 className="font-heading text-[28px] leading-tight md:text-[48px]">
                Account, storage and version questions
              </h2>
              <p className="mt-4 max-w-[42ch] text-base leading-relaxed text-foreground">
                Short answers on accounts, your comics and the Android build.
              </p>
            </div>
            <Accordion defaultValue={["account"]} className="mt-8 border-y">
              {QUESTIONS.map((item: Question, index: number) => (
                <AccordionItem key={item.value} value={item.value}>
                  <AccordionTrigger className="min-h-[44px] py-4 text-base md:py-5">
                    <span className="flex flex-1 items-baseline text-left">
                      <span aria-hidden="true" className="w-8 shrink-0 font-mono text-[13px] text-primary">
                        {String(index + 1).padStart(2, "0")}
                      </span>
                      {item.q}
                    </span>
                  </AccordionTrigger>
                  <AccordionContent className="pb-5">
                    <p className="max-w-[52ch] pl-8 text-base leading-relaxed text-foreground">
                      {item.a}
                    </p>
                  </AccordionContent>
                </AccordionItem>
              ))}
            </Accordion>
            <a
              href={RELEASES_URL}
              className="m-press mt-8 inline-flex h-12 w-full items-center justify-center gap-2 rounded-lg bg-primary px-6 text-base font-medium text-primary-foreground hover:bg-primary/90 focus-visible:ring-2 focus-visible:ring-ring sm:w-auto md:mt-10"
            >
              Download the APK
              <ArrowRight className="size-4" aria-hidden="true" />
            </a>
          </Reveal>
          <Reveal delay={120} className="flex justify-center md:col-span-6 md:col-start-7 md:min-w-0">
            <div className={READER_WIDTH_CLASS}>
            <ScreenshotDialog
              title="Reader screen"
              description="Comic page with a 1 / 24 page indicator in the reader"
              imageSrc={asset("/screenshots/reader.jpg")}
              width={READER_WIDTH}
              height={READER_HEIGHT}
            >
              <PhoneFrame
                src={asset("/screenshots/reader.jpg")}
                alt="Comic page with a 1 / 24 page indicator in the reader"
                width={READER_WIDTH}
                height={READER_HEIGHT}
                className="w-full"
              />
            </ScreenshotDialog>
            </div>
          </Reveal>
        </div>
      </div>
    </section>
  );
}
