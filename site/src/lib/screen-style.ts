import type { CSSProperties } from "react";

/**
 * Style of a `.screen` section: standard CSSProperties plus the `--h` /
 * `--hm` custom properties the screen box reads. React's CSSProperties
 * type has no index signature for custom properties, so the intersection
 * with a template-literal record is what admits them — no cast needed.
 */
export type ScreenVars = CSSProperties & Record<`--${string}`, string | number>;

/** Screens a section spans: exactly one or two (taste layout-v4). */
export type ScreenHeight = 1 | 2;

export interface ScreenStyleArgs {
  /** Screens at desktop widths. */
  h: ScreenHeight;
  /** Screens under 640px, when stacking needs more room. */
  hm?: ScreenHeight;
}

export function screenStyle({ h, hm }: ScreenStyleArgs): ScreenVars {
  return hm === undefined ? { "--h": h } : { "--h": h, "--hm": hm };
}
