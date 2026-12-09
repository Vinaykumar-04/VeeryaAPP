const BASE_PATH = process.env.NEXT_PUBLIC_BASE_PATH || "";

export function withBasePath(path: string): string {
  const normalized = path.startsWith("/") ? path : `/${path}`;
  return `${BASE_PATH}${normalized}`;
}

export const LINKS = {
  githubRepo: "https://github.com/Vinaykumar-04/VeeryaAPP",
  githubReleases: "https://github.com/Vinaykumar-04/VeeryaAPP/releases",
  directApk: withBasePath("/downloads/VeeryaCharya-v1.0.0.apk"),
  privacy: withBasePath("/privacy.html"),
  indusStore: "#download",
  supportEmail: "mailto:vinayvadla2580@gmail.com",
} as const;
