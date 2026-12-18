"use client";
import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import { api, errorMessage } from "@/lib/api";
import type { CalendarItem } from "@/lib/types";
import { CATEGORY_LABELS, categoryLabel, titleHref } from "@/lib/types";
import { EmptyState, ErrorState, Loading, Poster } from "@/components/ui";
export default function Page() {
  const [items, setItems] = useState<CalendarItem[] | null>(null);
  const [error, setError] = useState("");
  const load = useCallback(async () => { try { setItems(await api.calendar()); } catch (e) { setError(errorMessage(e)); } }, []);
  useEffect(() => { load(); }, [load]);
  const groups = new Map<string, CalendarItem[]>();
  items?.forEach(i => groups.set(i.date, [...(groups.get(i.date) || []), i]));
  return (<><h1>Calendário</h1><p className="muted">Estreias dos títulos da sua lista nos próximos dias.</p>
    {error && <ErrorState message={error} onRetry={load} />}
    {!error && !items && <Loading />}
    {items && items.length === 0 && <EmptyState title="Nenhuma estreia próxima" text="Adicione títulos à lista para ver as datas aqui." />}
    {[...groups.entries()].map(([date, list]) => (<section key={date}>
      <h2>{new Date(date + "T00:00:00").toLocaleDateString("pt-BR", { weekday: "long", day: "2-digit", month: "long" })}</h2>
      <div className="continue-list">{list.map((i, k) => (
        <article className="continue-card" key={k}>
          <Link href={titleHref(i.mediaType, i.tmdbId)}><Poster src={i.posterUrl} name={i.name} /></Link>
          <div className="continue-main"><span className="badge">{categoryLabel(i.category, i.mediaType)}</span>
            <div className="card-title"><Link href={titleHref(i.mediaType, i.tmdbId)}>{i.name}</Link></div>
            <p className="muted small">{i.seasonNumber != null ? `S${i.seasonNumber}E${i.episodeNumber} · ` : ""}{i.episodeName || ""}{i.platformName ? ` · ${i.platformName}` : ""}</p>
          </div></article>))}</div></section>))}</>);
}
