"use client";

import { useSession } from "@/hooks/use-session";
import { AuthForm } from "@/components/auth-form";

/** Shows its children to signed-in users and the sign-in form to everyone else. */
export function RequireSession({ children }: { children: React.ReactNode }) {
  const { session, ready } = useSession();

  if (!ready) return null;
  if (!session) return <AuthForm />;
  return <>{children}</>;
}
