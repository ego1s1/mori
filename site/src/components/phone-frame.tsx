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
        "rounded-[2rem] bg-[#17211a] p-2 shadow-[0_24px_48px_rgba(30,46,36,0.28)] ring-1 ring-foreground/15",
        className,
      )}
      style={{ aspectRatio: `${width} / ${height}`, ...style }}
    >
      <div className="h-full w-full overflow-hidden rounded-[1.6rem]">
        <Image
          src={src}
          alt={alt}
          width={width}
          height={height}
          priority={priority}
          sizes="(max-width: 768px) 50vw, (max-width: 1200px) 33vw, 348px"
          className="h-full w-full object-contain"
        />
      </div>
    </div>
  );
}
