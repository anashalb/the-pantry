"use client";

import { useEffect, useState } from "react";

const KEY = "pantry_user_id";

export function useUserId() {
  const [userId, setUserIdState] = useState<string | null>(null);

  useEffect(() => {
    setUserIdState(localStorage.getItem(KEY));
  }, []);

  function setUserId(id: string) {
    localStorage.setItem(KEY, id);
    setUserIdState(id);
  }

  function clearUserId() {
    localStorage.removeItem(KEY);
    setUserIdState(null);
  }

  return { userId, setUserId, clearUserId };
}
