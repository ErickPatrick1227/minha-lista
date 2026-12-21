"use client";
import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import { api, errorMessage } from "@/lib/api";
import type { HistoryItem } from "@/lib/types";
import { titleHref } from "@/lib/types";
import { EmptyState, ErrorState, Loading, Poster } from "@/components/ui";
export default function Page() {
  const [items, setItems] = useState<HistoryItem[] | null>(null);
  const [error, setError] = useState("");
  const load = useCallback(async () => { try { setItems(await api.history()); } catch (e) { setError(errorMessage(e)); } }, []);
  useEffect(() => { load(); }, [load]);
  return (<><h1>Histórico</h1><p className="muted">Episódios e filmes que você marcou, do mais recente pro mais antigo.</p>
    {error && <ErrorState message={error} onRetry={load} />}
    {!error && !items && <Loading />}
    {items && items.length === 0 && <EmptyState title="Sem histórico ainda" text="Marque um episódio ou conclua um filme e ele aparece aqui com a data." />}
    <div className="continue-list">{items?.map((i, k) => (
      <article className="continue-card" key={k}>
        <Link href={titleHref(i.mediaType, i.tmdbId)}><Poster src={i.posterUrl} name={i.name} /></Link>
        <div className="continue-main"><div className="card-title"><Link href={titleHref(i.mediaType, i.tmdbId)}>{i.name}</Link></div>
        <p className="muted small">
          {i.mediaType === "MOVIE" ? "Filme concluído"
            : (i.episodeCount || 0) > 1 ? `${i.episodeCount} episódios marcados de uma vez`
            : `S${i.seasonNumber}E${i.episodeNumber}`}
          {" · "}{new Date(i.watchedAt).toLocaleString("pt-BR")}</p></div>
      </article>))}</div></>);
}
