"use client";

import { useEffect, useRef, useState, type ReactNode } from "react";
import { cn } from "@/lib/utils";

/**
 * Scroll reveal in the popular-site style: content rises 18px and
 * fades in once when it enters the viewport. Progressive by design:
 * server render and no-JS show everything at rest, reduced motion
 * shows the finished state immediately. Transform and opacity only.
 */
export function Reveal({
  children,
  className,
  delay = 0,
  id,
}: {
  children: ReactNode;
  className?: string;
  delay?: number;
  id?: string;
}) {
  const ref = useRef<HTMLDivElement>(null);
  const [mounted, setMounted] = useState(false);
  const [entered, setEntered] = useState(false);

  useEffect(() => {
    const frame = requestAnimationFrame(() => setMounted(true));
    if (window.matchMedia("(prefers-reduced-motion: reduce)").matches) {
      const id = requestAnimationFrame(() => setEntered(true));
      return () => {
        cancelAnimationFrame(frame);
        cancelAnimationFrame(id);
      };
    }
    const el = ref.current;
    if (!el) return () => cancelAnimationFrame(frame);
    const observer = new IntersectionObserver(
      (entries) => {
        if (entries.some((entry) => entry.isIntersecting)) {
          setEntered(true);
          observer.disconnect();
        }
      },
      { threshold: 0.12, rootMargin: "0px 0px -6% 0px" },
    );
    observer.observe(el);
    return () => {
      cancelAnimationFrame(frame);
      observer.disconnect();
    };
  }, []);

  const hidden = mounted && !entered;

  return (
    <div
      id={id}
      ref={ref}
      className={cn(
        "transition-[opacity,transform] duration-700 ease-[cubic-bezier(0.22,1,0.36,1)] motion-reduce:transition-none",
        className,
      )}
      style={{
        transitionDelay: `${delay}ms`,
        ...(hidden ? { opacity: 0, transform: "translateY(18px)" } : {}),
      }}
    >
      {children}
    </div>
  );
}
