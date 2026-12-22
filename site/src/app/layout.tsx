import type { Metadata, Viewport } from "next";
import { Funnel_Sans } from "next/font/google";
import localFont from "next/font/local";
import Script from "next/script";
import "./globals.css";

const funnelDisplay = localFont({
  src: [
    { path: "./fonts/junicode/Junicode-Bold.woff2", weight: "700", style: "normal" },
    { path: "./fonts/junicode/Junicode-BoldItalic.woff2", weight: "700", style: "italic" },
  ],
  variable: "--font-funnel-display",
  display: "swap",
  fallback: ["Georgia", "serif"],
});

const funnelSans = Funnel_Sans({
  variable: "--font-funnel-sans",
  subsets: ["latin"],
  weight: ["400", "500", "600"],
});

const base = process.env.NEXT_PUBLIC_BASE_PATH || "";

export const viewport: Viewport = {
  themeColor: "#f4efe0",
};

export const metadata: Metadata = {
  metadataBase: new URL(`https://ego1s1.github.io${base || "/"}`),
  title: "Mori: Comics reader for Android",
  description:
    "Mori reads CBZ, CBR, CB7 and CBT comics on Android phones and tablets, fully offline, with no account, ads or tracking.",
  other: {
    "page-type": "software",
    "site-kind": "software",
  },
  openGraph: {
    title: "Mori: Comics reader for Android",
    description:
      "A reader that gets out of the way. Point Mori at a folder of comics and read where they sit.",
    type: "website",
    images: [`${base}/brand/mori-icon.svg`],
  },
  twitter: {
    card: "summary_large_image",
    title: "Mori: Comics reader for Android",
    description:
      "A reader that gets out of the way. Point Mori at a folder of comics and read where they sit.",
    images: [`${base}/brand/mori-icon.svg`],
  },
};

export default function RootLayout({
  children,
}: Readonly<{ children: React.ReactNode }>) {
  return (
    <html
      lang="en"
      data-type="software"
      data-radius="soft"
      data-buttons="solid"
      className={`${funnelDisplay.variable} ${funnelSans.variable} antialiased`}
    >
      <body className="min-h-full flex flex-col">
        {children}
        <Script src={`${base}/assets/fx-init.js`} type="module" strategy="afterInteractive" crossOrigin="anonymous" />
      </body>
    </html>
  );
}
