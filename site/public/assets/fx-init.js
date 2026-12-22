import { mountAll } from "./effects/fx.js";

/* Warm paper / ink forest palette, matched to globals.css tokens. */
const palette = ["#f4efe0", "#e7dfca", "#2e5b3e", "#4a7a5f", "#1e2e24", "#d9c99a"];
const run = () => mountAll(document, palette);
if ("requestIdleCallback" in window) {
  requestIdleCallback(run, { timeout: 1500 });
} else {
  run();
}
