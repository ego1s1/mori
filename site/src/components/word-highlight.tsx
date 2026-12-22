"use client";

import { useEffect, useRef, useState } from "react";
import { cn } from "@/lib/utils";

export interface WordHighlightProps {
  text: string;
  strong: string;
}

export function WordHighlight({ text, strong }: WordHighlightProps) {
  const ref = useRef<HTMLParagraphElement>(null);
  const [progress, setProgress] = useState<number | null>(null);
  const words = text.split(" ");

  useEffect(() => {
    if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) {
      const id = requestAnimationFrame(() => setProgress(1));
      return () => cancelAnimationFrame(id);
    }
    const el = ref.current;
    if (!el) return;
    let eased: number | null = null;
    let frame = 0;
    let last = 0;
    // The cascade runs across the paragraph's own passage through the lower
    // half of the viewport and finishes (target 1) before its top reaches
    // the viewport centre, so at rest — parked in its tile, or scrolled past
    // — every word is lit (taste moments.md: a scroll moment shows a
    // finished state inside its own section). The old driver measured
    // against the paragraph height alone, so the tail only lit once the
    // paragraph had left the centre, and its settle check could freeze the
    // easing mid-cascade with nobody rescheduling it.
    const FULL_AT = 0.5; // viewport fraction where the cascade completes
    const START_AT = 0.95; // viewport fraction where it begins
    const tick = (now: number) => {
      frame = 0;
      const dt = Math.min(now - last, 64);
      last = now;
      const rect = el.getBoundingClientRect();
      const vh = window.innerHeight;
      const span = (START_AT - FULL_AT) * vh;
      const target = Math.min(1, Math.max(0, (START_AT * vh - rect.top) / Math.max(span, 1)));
      if (eased === null) eased = target;
      else eased += (target - eased) * (1 - Math.exp(-dt / 90));
      if (Math.abs(target - eased) < 0.002) eased = target;
      setProgress(eased);
      if (eased !== target) frame = requestAnimationFrame(tick);
    };
    const onScroll = () => {
      if (!frame) {
        last = performance.now();
        frame = requestAnimationFrame(tick);
      }
    };
    onScroll();
    window.addEventListener("scroll", onScroll, { passive: true });
    window.addEventListener("resize", onScroll);
    return () => {
      window.removeEventListener("scroll", onScroll);
      window.removeEventListener("resize", onScroll);
      if (frame) cancelAnimationFrame(frame);
    };
  }, []);

  // Before measuring (server render, no JS) every word reads in full ink.
  const lit = progress === null ? words.length : Math.round(progress * words.length);

  return (
    <p
      ref={ref}
      className="font-heading text-[32px] leading-[1.25] text-balance md:text-[clamp(48px,4.2vw,64px)] md:leading-[1.12]"
    >
      {words.map((word, i) => {
        const clean = word.replace(/[^A-Za-z ]/g, "");
        const isStrong = clean.toLowerCase() === strong.toLowerCase();
        return (
          <span
            key={`${word}-${i}`}
            className={cn(
              "transition-colors duration-200 motion-reduce:transition-none",
              i < lit
                ? isStrong
                  ? "text-primary"
                  : "text-foreground"
                : "text-foreground/65",
            )}
          >
            {word}{" "}
          </span>
        );
      })}
    </p>
  );
}
