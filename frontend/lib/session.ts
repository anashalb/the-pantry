// The signed-in user's access token, kept in localStorage so it survives a reload.

export interface Session {
  userId: string;
  token: string;
  /** Epoch milliseconds after which the token is no longer accepted. */
  expiresAt: number;
}

const KEY = "pantry_session";
const CHANGE_EVENT = "pantry-session-change";

/** The stored session exactly as saved, or null. */
export function readRawSession(): string | null {
  if (typeof window === "undefined") return null;
  try {
    return window.localStorage.getItem(KEY);
  } catch {
    return null;
  }
}

/** Turns a stored session into a usable one; null if it is missing, malformed or expired. */
export function parseSession(raw: string | null): Session | null {
  if (!raw) return null;
  try {
    const session = JSON.parse(raw) as Session;
    if (!session.token || !session.userId || session.expiresAt <= Date.now()) return null;
    return session;
  } catch {
    return null;
  }
}

export function readSession(): Session | null {
  return parseSession(readRawSession());
}

export function writeSession(session: Session): void {
  window.localStorage.setItem(KEY, JSON.stringify(session));
  window.dispatchEvent(new Event(CHANGE_EVENT));
}

export function clearSession(): void {
  window.localStorage.removeItem(KEY);
  window.dispatchEvent(new Event(CHANGE_EVENT));
}

/** Calls the listener when the session changes in this tab or another one. */
export function onSessionChange(listener: () => void): () => void {
  window.addEventListener(CHANGE_EVENT, listener);
  window.addEventListener("storage", listener);
  return () => {
    window.removeEventListener(CHANGE_EVENT, listener);
    window.removeEventListener("storage", listener);
  };
}
