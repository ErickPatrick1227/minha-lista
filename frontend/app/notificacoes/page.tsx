"use client";
import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import { api, errorMessage } from "@/lib/api";
import type { AppNotification } from "@/lib/types";
import { titleHref } from "@/lib/types";
import { EmptyState, ErrorState, Loading } from "@/components/ui";
export default function Page() {
  const [items, setItems] = useState<AppNotification[] | null>(null);
  const [error, setError] = useState("");
  const load = useCallback(async () => { try { setItems(await api.notifications()); } catch (e) { setError(errorMessage(e)); } }, []);
  useEffect(() => { load(); }, [load]);
  return (<><h1>Notificações</h1>
    <p className="muted">Episódios e estreias dos títulos da sua lista, hoje e amanhã.</p>
    {items && items.some(i => !i.read) && <button className="btn btn-sm" onClick={async () => { await api.markAllNotificationsRead(); load(); }}>Marcar todas como lidas</button>}
    {error && <ErrorState message={error} onRetry={load} />}
    {!error && !items && <Loading />}
    {items && items.length === 0 && <EmptyState title="Nada por aqui" text="Quando um episódio da sua lista sair hoje ou amanhã, avisamos aqui." />}
    <div className="continue-list">{items?.map(n => (
      <article className="continue-card" key={n.id} style={{ opacity: n.read ? .65 : 1 }}>
        <div className="continue-main"><p style={{ margin: 0 }}>{n.message}</p>
        {n.tmdbId && n.mediaType && <Link className="btn btn-sm" href={titleHref(n.mediaType, n.tmdbId)} onClick={() => api.markNotificationRead(n.id)}>Abrir título</Link>}
        </div></article>))}</div></>);
}
