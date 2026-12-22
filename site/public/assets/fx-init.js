import { mountAll } from "./effects/fx.js";

const palette = ["#121017", "#1c1926", "#2c2740", "#3d3558", "#574a7d", "#191724"];
const run = () => mountAll(document, palette);
if ("requestIdleCallback" in window) {
  requestIdleCallback(run, { timeout: 1500 });
} else {
  run();
}
