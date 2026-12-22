"use client";

import { useEffect, useState } from "react";
import { Pause, Play, Bookmark } from "lucide-react";
import { Card, CardAction, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { cn } from "@/lib/utils";

const STEPS = [
  "Open a comic from your shelf",
  "Progress saves itself, page by page",
  "Resume right where you stopped",
] as const;

type ReadingStep = (typeof STEPS)[number];
const STEP_MS = 1200;

export function HeroLoopCard() {
  const [active, setActive] = useState(0);
  const [paused, setPaused] = useState(false);
  const [still, setStill] = useState(false);
  const [round, setRound] = useState(0);
  const activeStep: ReadingStep = STEPS[active];

  useEffect(() => {
    const query = window.matchMedia("(prefers-reduced-motion: reduce)");
    const update = () => setStill(query.matches);
    update();
    query.addEventListener("change", update);
    return () => query.removeEventListener("change", update);
  }, []);

  useEffect(() => {
    if (paused || still) return;
    const id = window.setTimeout(() => {
      setActive((step) => (step + 1) % STEPS.length);
    }, STEP_MS);
    return () => window.clearTimeout(id);
  }, [active, paused, still, round]);

  return (
    <Card
      className="card w-[212px] bg-card shadow-[0_16px_40px_rgba(30,46,36,0.25)] ring-1 ring-foreground/20 sm:w-[280px]"
      onPointerEnter={(event) => {
        if (event.pointerType !== "mouse" || paused || still) return;
        setActive(0);
        setRound((value) => value + 1);
      }}
    >
      <CardHeader className="pb-2">
        <CardTitle className="flex items-center gap-2 text-base">
          <Bookmark className="size-4 text-primary" aria-hidden="true" />
          Continue reading
        </CardTitle>
        <CardAction>
          <button
            type="button"
            onClick={() => setPaused((value) => !value)}
            aria-label={paused ? "Play the reading steps" : "Pause the reading steps"}
            aria-pressed={paused}
            className="relative grid size-8 cursor-pointer place-items-center rounded-full bg-primary text-primary-foreground transition-opacity duration-150 after:absolute after:-inset-2 after:content-[''] hover:opacity-85 focus-visible:ring-2 focus-visible:ring-ring motion-reduce:hidden"
          >
            {paused ? <Play className="size-4" /> : <Pause className="size-4" />}
          </button>
        </CardAction>
      </CardHeader>
      <CardContent className="pb-1 sm:pb-4">
        <p className="text-sm leading-snug text-foreground sm:hidden">{activeStep}</p>
        <ol className="hidden space-y-2 sm:block">
          {STEPS.map((step, index) => {
            const lit = still || index === active;
            return (
              <li key={step} className="flex gap-2">
                <span
                  aria-hidden="true"
                  className={cn(
                    "mt-1 h-4 w-0.5 origin-top rounded-full bg-primary transition-transform duration-300 motion-reduce:transition-none",
                    lit ? "scale-y-100" : "scale-y-0",
                  )}
                />
                <p
                  className={cn(
                    "text-sm leading-snug transition-[opacity,transform] duration-300 motion-reduce:transition-none",
                    lit ? "translate-x-0 opacity-100" : "-translate-x-0.5 opacity-100",
                  )}
                >
                  {step}
                </p>
              </li>
            );
          })}
        </ol>
        <div className="mt-3 hidden gap-1 sm:flex" aria-hidden="true">
          {STEPS.map((step, index) => (
            <span
              key={step}
              className="h-0.5 flex-1 overflow-hidden rounded-full bg-foreground/15"
            >
              <span
                className={cn(
                  "block h-full origin-left bg-primary transition-transform duration-300 motion-reduce:transition-none",
                  still || index === active ? "scale-x-100" : "scale-x-0",
                )}
              />
            </span>
          ))}
        </div>
      </CardContent>
    </Card>
  );
}
