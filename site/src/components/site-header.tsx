"use client";

import { useEffect, useRef, useState } from "react";
import { Menu, X } from "lucide-react";
import { Button } from "@/components/ui/button";
import { RELEASES_URL } from "@/lib/asset";
import { smoothScrollToId } from "@/lib/scroll";
import { BrandMark } from "@/components/brand-mark";

const LINKS = [
  { label: "Library", href: "#screens" },
  { label: "Reader", href: "#reader" },
  { label: "Download", href: "#download" },
  { label: "Questions", href: "#questions" },
] as const;

type HeaderLink = (typeof LINKS)[number];

export function SiteHeader() {
  const [open, setOpen] = useState(false);
  const menuButtonRef = useRef<HTMLButtonElement>(null);

  useEffect(() => {
    if (!open) return;
    const onKeyDown = (event: KeyboardEvent) => {
      if (event.key !== "Escape") return;
      setOpen(false);
      menuButtonRef.current?.focus();
    };
    document.addEventListener("keydown", onKeyDown);
    return () => document.removeEventListener("keydown", onKeyDown);
  }, [open]);

  const goTo = (href: HeaderLink["href"] | "#top") => (event: React.MouseEvent) => {
    const id = href.slice(1);
    if (id && smoothScrollToId(id)) {
      event.preventDefault();
      setOpen(false);
    }
  };

  return (
    <header className="fixed inset-x-0 top-0 z-10 border-b border-border bg-background">
      <div className="wrap flex h-[72px] items-center justify-between gap-4">
        <a
          href="#top"
          className="sr-only focus:not-sr-only focus:absolute focus:top-2 focus:left-2 focus:z-20 focus:rounded-md focus:bg-primary focus:px-4 focus:py-2 focus:text-primary-foreground"
        >
          Skip to content
        </a>
        <a href="#top" onClick={goTo("#top")} className="flex min-h-[44px] items-center gap-3" aria-label="Mori home">
          <span className="grid size-9 place-items-center overflow-hidden rounded-[10px] ring-1 ring-primary/30">
            <BrandMark className="size-9" />
          </span>
          <span className="font-heading text-[20px] font-medium tracking-tight">Mori</span>
        </a>

        <nav className="hidden items-center gap-8 md:flex" aria-label="Sections">
          {LINKS.map((link) => (
            <a
              key={link.href}
              href={link.href}
              onClick={goTo(link.href)}
              className="m-link flex min-h-[44px] items-center text-[15px] font-medium text-foreground hover:text-foreground"
            >
              {link.label}
            </a>
          ))}
        </nav>

        <div className="flex items-center gap-2">
          <Button
            nativeButton={false} render={<a href={RELEASES_URL} />}
            className="m-press h-11 px-5 text-base max-md:hidden"
          >
            Download
          </Button>
          <Button
            ref={menuButtonRef}
            type="button"
            variant="outline"
            size="icon-lg"
            className="size-11 md:hidden"
            aria-expanded={open}
            aria-controls="mobile-menu"
            aria-label={open ? "Close menu" : "Open menu"}
            onClick={() => setOpen((v) => !v)}
          >
            {open ? <X /> : <Menu />}
          </Button>
        </div>
      </div>

      {open && (
        <nav id="mobile-menu" className="border-t border-border md:hidden" aria-label="Sections">
          <div className="wrap flex flex-col py-2">
            {LINKS.map((link) => (
              <a
                key={link.href}
                href={link.href}
                onClick={goTo(link.href)}
                className="flex h-14 items-center text-base font-medium"
              >
                {link.label}
              </a>
            ))}
            <Button
              nativeButton={false} render={<a href={RELEASES_URL} />}
              className="m-press my-3 h-12 text-base"
            >
              Download
            </Button>
          </div>
        </nav>
      )}
    </header>
  );
}
