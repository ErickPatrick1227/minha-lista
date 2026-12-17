"use client";
import Link from "next/link";
import { usePathname, useRouter } from "next/navigation";
import { useEffect, useState } from "react";
import { getToken } from "@/lib/api";

const NAV = [
  { href: "/", label: "Início", icon: "⌂" },
  { href: "/buscar", label: "Buscar", icon: "⌕" },
  { href: "/lista", label: "Lista", icon: "☰" },
  { href: "/em-breve", label: "Em breve", icon: "◷" },
  { href: "/config", label: "Config", icon: "⚙" },
];

export function BottomNav() {
  const pathname = usePathname();
  if (["/login", "/register", "/verificar-email", "/esqueci-senha"].includes(pathname)) return null;
  return (
    <nav className="bottom-nav" aria-label="Navegação principal">
      {NAV.map((item) => {
        const active = item.href === "/" ? pathname === "/" : pathname.startsWith(item.href);
        return (
          <Link key={item.href} href={item.href} className={`nav-item ${active ? "nav-active" : ""}`} aria-current={active ? "page" : undefined}>
            <span className="nav-icon" aria-hidden="true">{item.icon}</span>
            <span>{item.label}</span>
          </Link>
        );
      })}
    </nav>
  );
}

export function AuthGuard({ children }: { children: React.ReactNode }) {
  const pathname = usePathname();
  const router = useRouter();
  const [ready, setReady] = useState(false);
  const isPublic = ["/login", "/register", "/verificar-email", "/esqueci-senha"].includes(pathname);
  useEffect(() => {
    if (!isPublic && !getToken()) { router.replace("/login"); setReady(false); }
    else setReady(true);
  }, [isPublic, pathname, router]);
  if (!isPublic && !ready) return <div className="state"><div className="spinner" aria-hidden="true" /><p>Carregando…</p></div>;
  return <>{children}</>;
}

export function ServiceWorkerRegister() {
  useEffect(() => {
    if ("serviceWorker" in navigator) navigator.serviceWorker.register("/sw.js").catch(() => { /* PWA é opcional */ });
  }, []);
  return null;
}
