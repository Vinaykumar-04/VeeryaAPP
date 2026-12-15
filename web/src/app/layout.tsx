import type { Metadata, Viewport } from "next";
import { Anton, Plus_Jakarta_Sans, JetBrains_Mono } from "next/font/google";
import { Navbar } from "@/components/sections/Navbar";
import { SiteFooter } from "@/components/sections/SiteFooter";
import { CookieBanner } from "@/components/compliance/CookieBanner";
import { DownloadFeedbackNotice } from "@/components/compliance/DownloadFeedbackNotice";
import "./globals.css";

const anton = Anton({
  subsets: ["latin"],
  variable: "--font-display",
  display: "swap",
  weight: ["400"],
});

const jakarta = Plus_Jakarta_Sans({
  subsets: ["latin"],
  variable: "--font-sans",
  display: "swap",
  weight: ["300", "400", "500", "600", "700"],
});

const jetbrainsMono = JetBrains_Mono({
  subsets: ["latin"],
  variable: "--font-mono",
  display: "swap",
  weight: ["500", "700"],
});

export const metadata: Metadata = {
  title: "Veerya Charya — Habit, Streak, Train, Fuel & Wellness for Android",
  description:
    "An Android companion combining scheduled habits, automatic streaks, Katch-McArdle macro tracking, strength workouts, and daily wellness. Download v1.0.0 APK directly (Indus Appstore in review).",
};

export const viewport: Viewport = {
  themeColor: "#000000",
  width: "device-width",
  initialScale: 1,
};

export default function RootLayout({
  children,
}: Readonly<{
  children: React.ReactNode;
}>) {
  return (
    <html
      lang="en"
      className={`${anton.variable} ${jakarta.variable} ${jetbrainsMono.variable} dark`}
    >
      <body className="flex min-h-screen flex-col bg-black font-sans text-white antialiased">
        <Navbar />
        <div className="flex-1">{children}</div>
        <SiteFooter />
        <DownloadFeedbackNotice />
        <CookieBanner />
      </body>
    </html>
  );
}
