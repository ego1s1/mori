# Mori showcase site plan

Kind: software (comic reader app). Main action: Download the APK.
Voice: technical-dry. Facts in sentences, mechanisms named, no virtue words.

Line 2 (deal): hero collage; palette from the app's own dark seed (deep ink
ground, pale lavender primary, gold moon reserved for the brand mark)
because it matches the app's dark screens; type pairing carried over from
the Iridium site (Junicode serif semibold for display, Funnel Sans text,
monospace labels); grain-gradient effect dealt for the hero frame;
one-page anchor sections; footer-statement; close-type; rhythm
surface-pairs; buttons solid; mark stack. Moments: hero card loop plus
word-highlight statement. Sections were refactored into disjoint files
under src/components/sections/.

Structure replicated from ../iridium/site (Next.js static export, shadcn
components, GitHub Pages workflow). Screens are real captures from the
running app (senpai's phone shots, trimmed of the system status bar /
home indicator), not ASO renders: library and reader keep their
filenames; pages (page-thumbnail sheet) took the third screens slot
over the retired detail crop; appearance (Appearance settings) feeds
the themes tab, replacing the old appear crop. The stats tab shows the
reading-settings capture instead of a stats screen: the fresh stats
captures showed the pre-fix broken display (0 pages turned) and were
not shipped, and the old ASO stats crop was a mock ("Segments read",
"estimated") the app never shipped — deleted with the retired detail
and appear crops. Recapture Stats after the pages-turned fix lands and
swap the tab image back. Captions describe only what is visible.

Sections:
- hero (collage, 1 screen): h1, lead, Download the APK, reader screen in
  the art frame over the dealt grain-gradient effect, continue-reading
  loop card.
- screens (1 screen): library, reader and pages screens in phone frames
  on a ruled ground.
- statement (1 screen): word-highlight offline statement, fact cards for
  offline use, the Apache 2.0 licence, and reading stats.
- reader (1 screen): tabs for the highlighted areas: stats, themes,
  interface.
- storage (1 screen): account, storage, format and version questions
  beside the reader screen.
- footer (1 screen): close-type call to action, legal row.
