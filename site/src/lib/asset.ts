const base = process.env.NEXT_PUBLIC_BASE_PATH || "";

export function asset(path: string): string {
  return `${base}${path}`;
}

export const RELEASES_URL = "https://github.com/ego1s1/mori/releases";
export const REPO_URL = "https://github.com/ego1s1/mori";
export const OBTAINIUM_URL =
  "obtainium://app/%7B%22id%22%3A%20%22com.mori.reader%22%2C%20%22url%22%3A%20%22https%3A%2F%2Fgithub.com%2Fego1s1%2Fmori%22%2C%20%22author%22%3A%20%22ego1s1%22%2C%20%22name%22%3A%20%22Mori%22%7D";
