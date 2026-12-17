"use client";

import { useEffect, useState } from "react";
import { api } from "@/lib/api";
import type { UnitDto } from "@/lib/types";

// The backend owns the list of valid units; fetch it once and share it.
let cached: Promise<UnitDto[]> | null = null;

function loadUnits(): Promise<UnitDto[]> {
  if (!cached) {
    cached = api.units.list().catch((err) => {
      cached = null;
      throw err;
    });
  }
  return cached;
}

export function useUnits() {
  const [units, setUnits] = useState<UnitDto[]>([]);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    let active = true;
    loadUnits()
      .then((result) => {
        if (active) setUnits(result);
      })
      .catch((err: unknown) => {
        if (active) setError(err instanceof Error ? err.message : "Failed to load units");
      });
    return () => {
      active = false;
    };
  }, []);

  return { units, error };
}
