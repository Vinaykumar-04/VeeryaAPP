import type { Metadata } from "next";
import { DownloadPageClient } from "@/components/sections/DownloadPageClient";

export const metadata: Metadata = {
  title: "Download Veerya Charya v1.0.0 — Thank You & Feedback",
  description:
    "Thank you for choosing Veerya Charya. Download the signed v1.0.0 Android APK (7.04 MB) and share your feedback for v1.1.",
};

export default function DownloadPage() {
  return <DownloadPageClient />;
}
