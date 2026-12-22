"use client";

import { useEffect, useRef, useState } from "react";
import { cn } from "@/lib/utils";

export function WordHighlight({ text, strong }: { text: string; strong: string }) {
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
    // Ease toward the scroll target so words light in a soft cascade instead of
    // jumping a whole word per scroll tick. The 90ms time constant keeps it
    // frame-rate independent and settles well under the 200ms colour transition.
    const tick = (now: number) => {
      frame = 0;
      const dt = Math.min(now - last, 64);
      last = now;
      const rect = el.getBoundingClientRect();
      const vh = window.innerHeight;
      const p = (vh * 0.5 - rect.top) / Math.max(rect.height, 1);
      const target = Math.min(1, Math.max(0, p));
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
      className="font-heading text-[26px] leading-[1.2] text-balance md:text-[64px] md:leading-[1.1]"
    >
      {words.map((word, i) => {
        const clean = word.replace(/[^A-Za-z ]/g, "");
        const isStrong = clean.toLowerCase() === strong.toLowerCase();
        return (
          <span
            key={i}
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
