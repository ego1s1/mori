"use client";

import type { ReactNode } from "react";
import { Maximize2 } from "lucide-react";
import {
  Dialog,
  DialogContent,
  DialogDescription,
  DialogTitle,
  DialogTrigger,
} from "@/components/ui/dialog";

export function ScreenshotDialog({
  title,
  description,
  imageSrc,
  children,
}: {
  title: string;
  description: string;
  imageSrc: string;
  children: ReactNode;
}) {
  return (
    <Dialog>
      <DialogTrigger
        className="m-zoom m-lift group relative flex shrink-0 snap-start cursor-pointer rounded-[2rem] text-left"
        aria-label={`Open larger view: ${title}`}
      >
        {children}
        <span
          aria-hidden="true"
          className="pointer-events-none absolute inset-x-0 bottom-0 h-16 rounded-b-[2rem] bg-gradient-to-t from-black/40 to-transparent opacity-0 transition-opacity duration-200 ease-out group-hover:opacity-100 group-focus-visible:opacity-100 motion-reduce:transition-none"
        />
        <span
          aria-hidden="true"
          className="pointer-events-none absolute inset-x-0 bottom-3 flex translate-y-1 justify-center opacity-0 transition-[opacity,transform] duration-200 ease-out group-hover:translate-y-0 group-hover:opacity-100 group-focus-visible:translate-y-0 group-focus-visible:opacity-100 motion-reduce:translate-y-0 motion-reduce:transition-none"
        >
          <span className="grid size-8 place-items-center rounded-full bg-background/90 text-foreground ring-1 ring-foreground/20">
            <Maximize2 className="size-4" />
          </span>
        </span>
      </DialogTrigger>
      <DialogContent className="max-h-[92svh] w-auto max-w-[92vw] overflow-hidden p-2 sm:max-w-md">
        <DialogTitle className="sr-only">{title}</DialogTitle>
        <DialogDescription className="sr-only">{description}</DialogDescription>
        <img
          src={imageSrc}
          alt={title}
          width={440}
          height={660}
          className="max-h-[86svh] w-auto rounded-xl object-contain"
        />
      </DialogContent>
    </Dialog>
  );
}
