"use client";

import { useMemo, useSyncExternalStore } from "react";
import { clearSession, onSessionChange, parseSession, readRawSession } from "@/lib/session";

const noSubscription = () => () => {};

/**
 * The current session, or null when signed out. `ready` is false until the browser's
 * storage has been read, so pages can avoid flashing the signed-out view on load.
 */
export function useSession() {
  const raw = useSyncExternalStore(onSessionChange, readRawSession, () => null);
  const ready = useSyncExternalStore(noSubscription, () => true, () => false);
  const session = useMemo(() => parseSession(raw), [raw]);

  return { session, ready, signOut: clearSession };
}
