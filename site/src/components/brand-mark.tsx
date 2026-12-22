/**
 * Mori brand mark: the launcher night-scene glyph — gold moon over
 * forest hills — simplified from design/mori-icon.svg to the site palette.
 */
export function BrandMark({ className }: { className?: string }) {
  return (
    <svg viewBox="0 0 108 108" className={className} aria-hidden="true" focusable="false">
      <rect width="108" height="108" rx="24" fill="#191724" />
      <circle cx="74" cy="26" r="10" fill="#E8A94F" />
      <path d="M0,58 C20,52 36,54 52,60 C68,66 86,64 108,56 L108,108 L0,108 Z" fill="#2E3830" />
      <path d="M0,76 C24,70 44,72 64,78 C80,83 94,82 108,74 L108,108 L0,108 Z" fill="#161C1A" />
    </svg>
  );
}
