import type { CSSProperties } from "react";
import Image from "next/image";
import { cn } from "@/lib/utils";

export interface PhoneFrameProps {
  /** Screenshot path, already base-prefixed via `asset()`. */
  src: string;
  alt: string;
  /** Intrinsic pixel width of the screenshot file. */
  width: number;
  /** Intrinsic pixel height of the screenshot file. */
  height: number;
  className?: string;
  style?: CSSProperties;
  priority?: boolean;
}

export function PhoneFrame({ src, alt, width, height, className, style, priority }: PhoneFrameProps) {
  return (
    <div
      className={cn(
        "overflow-hidden rounded-[1.75rem] bg-card ring-1 ring-foreground/10",
        className,
      )}
      style={{ aspectRatio: `${width} / ${height}`, ...style }}
    >
      <Image
        src={src}
        alt={alt}
        width={width}
        height={height}
        priority={priority}
        sizes="(max-width: 768px) 50vw, (max-width: 1200px) 33vw, 348px"
        className="block h-full w-full object-cover"
      />
    </div>
  );
}
