import type { ReactNode } from "react";

export interface RevealProps {
  children: ReactNode;
  className?: string;
  /** Kept for call-site compatibility; content renders at rest, never gated on scroll. */
  delay?: number;
  id?: string;
}

/**
 * Plain section wrapper. Taste forbids scroll-reveal: every card, row and
 * tile shows at rest, with or without script. The only entrance on the
 * page is the hero's load animation (`data-enter` in globals.css).
 */
export function Reveal({ children, className, id }: RevealProps) {
  return (
    <div id={id} className={className}>
      {children}
    </div>
  );
}
