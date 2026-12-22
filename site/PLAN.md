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
components, GitHub Pages workflow). Screens are renders of the panels in
../aso/screenshots.html (.panel .hero crops at 928px, JPEG q85):
reader, library, detail, stats, appear. Captions describe only what is
visible in each crop.

Sections:
- hero (collage, 1 screen): h1, lead, Download the APK, reader screen in
  the art frame over the dealt grain-gradient effect, continue-reading
  loop card.
- screens (1 screen): library, reader and detail screens in phone frames
  on a ruled ground.
- statement (1 screen): word-highlight offline statement, fact cards for
  offline use, the Apache 2.0 licence, and reading stats.
- reader (1 screen): tabs for the highlighted areas: stats, themes,
  interface.
- storage (1 screen): account, storage, format and version questions
  beside the reader screen.
- footer (1 screen): close-type call to action, legal row.
