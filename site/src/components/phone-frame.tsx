import type { CSSProperties } from "react";
import { cn } from "@/lib/utils";

export function PhoneFrame({
  src,
  alt,
  className,
  style,
}: {
  src: string;
  alt: string;
  className?: string;
  style?: CSSProperties;
}) {
  return (
    <div
      className={cn(
        "rounded-[2rem] bg-[#0d0b12] p-2 shadow-[0_24px_48px_rgba(0,0,0,0.45)] ring-1 ring-foreground/15",
        className,
      )}
      style={style ?? { aspectRatio: "928 / 1412" }}
    >
      <div className="h-full w-full overflow-hidden rounded-[1.6rem]">
        <img
          src={src}
          alt={alt}
          width={440}
          height={660}
          loading="lazy"
          decoding="async"
          className="h-full w-full object-contain"
        />
      </div>
    </div>
  );
}
