import type { Metadata, Viewport } from "next";
import Link from "next/link";
import { AuthGuard, BottomNav, ServiceWorkerRegister } from "@/components/chrome";
import "./globals.css";

export const metadata: Metadata = {
  title: "Minha Lista — séries, filmes e mais",
  description: "Acompanhe o que você assiste: séries, filmes, animes e doramas.",
  manifest: "/manifest.webmanifest",
  icons: { icon: "/icons/icon.svg", apple: "/icons/icon-192.png" },
  appleWebApp: { capable: true, statusBarStyle: "black-translucent", title: "Minha Lista" },
};
export const viewport: Viewport = { themeColor: "#0b0e14", width: "device-width", initialScale: 1 };

export default function RootLayout({ children }: { children: React.ReactNode }) {
  return (
    <html lang="pt-BR">
      <body>
        <ServiceWorkerRegister />
        <header className="topbar"><Link href="/" className="logo">Minha<span>Lista</span></Link></header>
        <main className="shell">
          <AuthGuard>{children}</AuthGuard>
          <footer className="footer">
            Este produto usa a API do TMDB, mas não é endossado ou certificado pelo TMDB.<br />
            Dados de disponibilidade: JustWatch.
          </footer>
        </main>
        <BottomNav />
      </body>
    </html>
  );
}
