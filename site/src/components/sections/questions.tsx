import {
  Accordion,
  AccordionContent,
  AccordionItem,
  AccordionTrigger,
} from "@/components/ui/accordion";
import { PhoneFrame } from "@/components/phone-frame";
import { ScreenshotDialog } from "@/components/screenshot-dialog";
import { asset } from "@/lib/asset";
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
];

export function QuestionsSection() {
  return (
    <section id="storage" className="screen" style={{ "--h": 1, "--hm": 2 } as React.CSSProperties}>
      <div className="wrap">
        <div className="grid flex-1 items-start gap-6 md:grid-cols-12">
          <Reveal
            id="questions"
            className="flex scroll-mt-[120px] flex-col md:col-span-5 md:min-h-[580px] md:justify-between"
          >
            <div>
              <h2 className="font-heading text-[28px] leading-tight md:text-[48px]">
                Account, storage and version questions
              </h2>
              <p className="mt-4 max-w-[42ch] text-base leading-relaxed text-foreground/80">
                Short answers on accounts, your comics and the Android build.
              </p>
            </div>
            <Accordion defaultValue={["account"]} className="mt-8 border-y">
              {QUESTIONS.map((item, index) => (
                <AccordionItem key={item.value} value={item.value}>
                  <AccordionTrigger className="py-4 text-base md:py-6">
                    <span className="flex flex-1 items-baseline text-left">
                      <span
                        aria-hidden="true"
                        className="w-8 shrink-0 font-mono text-xs text-primary"
                      >
                        {String(index + 1).padStart(2, "0")}
                      </span>
                      {item.q}
                    </span>
                  </AccordionTrigger>
                  <AccordionContent className="pb-6">
                    <p className="max-w-[52ch] pl-8 text-base leading-relaxed text-foreground/80">
                      {item.a}
                    </p>
                  </AccordionContent>
                </AccordionItem>
              ))}
            </Accordion>
          </Reveal>
          <Reveal delay={120} className="flex justify-start md:col-span-6 md:col-start-7 md:justify-center">
            <ScreenshotDialog
              title="Reader screen"
              description="Comic page with a 1 / 24 page indicator in the reader"
              imageSrc={asset("/screenshots/reader.jpg")}
            >
              <PhoneFrame
                src={asset("/screenshots/reader.jpg")}
                alt="Comic page with a 1 / 24 page indicator in the reader"
                className="mx-auto w-[258px] max-md:w-[240px]"
                style={{ aspectRatio: "928 / 1310" }}
              />
            </ScreenshotDialog>
          </Reveal>
        </div>
      </div>
    </section>
  );
}
