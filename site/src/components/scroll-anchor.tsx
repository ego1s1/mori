"use client";

import type { ReactNode } from "react";
import { smoothScrollToId } from "@/lib/scroll";

export interface ScrollAnchorProps {
  href: string;
  className?: string;
  children?: ReactNode;
  onClick?: () => void;
}

export function ScrollAnchor({ href, className, children, onClick }: ScrollAnchorProps) {
  return (
    <a
      href={href}
      className={className}
      onClick={(event) => {
        if (href.startsWith("#") && href.length > 1 && smoothScrollToId(href.slice(1))) {
          event.preventDefault();
        }
        onClick?.();
      }}
    >
      {children}
    </a>
  );
}
