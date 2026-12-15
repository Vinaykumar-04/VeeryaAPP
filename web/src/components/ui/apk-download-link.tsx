"use client";

import * as React from "react";
import { APK_FILENAME, LINKS } from "@/lib/assets";

export const APK_DOWNLOAD_EVENT = "veerya:apk-download";

export function dispatchApkDownloadEvent(source?: string) {
  if (typeof window !== "undefined") {
    window.dispatchEvent(
      new CustomEvent(APK_DOWNLOAD_EVENT, { detail: { source: source ?? "site" } })
    );
  }
}

type ApkDownloadLinkProps = Omit<
  React.AnchorHTMLAttributes<HTMLAnchorElement>,
  "href" | "download"
> & {
  source?: string;
};

export function ApkDownloadLink({
  source,
  onClick,
  children,
  ...props
}: ApkDownloadLinkProps) {
  return (
    <a
      href={LINKS.directApk}
      download={APK_FILENAME}
      onClick={(event) => {
        dispatchApkDownloadEvent(source);
        onClick?.(event);
      }}
      {...props}
    >
      {children}
    </a>
  );
}
