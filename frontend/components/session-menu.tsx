"use client";

import { useSession } from "@/hooks/use-session";
import { Button } from "@/components/ui/button";

export function SessionMenu() {
  const { session, signOut } = useSession();

  if (!session) return null;

  return (
    <Button
      variant="ghost"
      size="sm"
      onClick={() => {
        signOut();
        window.location.assign("/");
      }}
    >
      Sign out
    </Button>
  );
}
