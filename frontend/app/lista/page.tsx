"use client";
import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import { api, errorMessage } from "@/lib/api";
import type { LibraryEntry, LibraryStatus } from "@/lib/types";
import { CATEGORY_LABELS, STATUS_LABELS, titleHref } from "@/lib/types";
import { EmptyState, ErrorState, Loading, Poster, ProgressBar, Stars } from "@/components/ui";

const TABS: { value: LibraryStatus | ""; label: string }[] = [
  { value: "", label: "Tudo" },
  ...(Object.entries(STATUS_LABELS) as [LibraryStatus, string][]).map(([value, label]) => ({ value, label })),
];

export default function ListaPage() {
  const [tab, setTab] = useState<LibraryStatus | "">("");
  const [items, setItems] = useState<LibraryEntry[] | null>(null);
  const [error, setError] = useState("");

  const load = useCallback(async () => {
    setItems(null); setError("");
    try { setItems(await api.library(tab || undefined)); }
    catch (err) { setError(errorMessage(err)); }
  }, [tab]);
  useEffect(() => { load(); }, [load]);

  return (
    <>
      <h1>Minha lista</h1>
      <div className="chips" role="tablist" aria-label="Filtrar por status">
        {TABS.map((t) => (
          <button key={t.label} role="tab" aria-selected={tab === t.value}
            className={`chip ${tab === t.value ? "chip-active" : ""}`}
            onClick={() => setTab(t.value)}>{t.label}</button>
        ))}
      </div>
      {error && <ErrorState message={error} onRetry={load} />}
      {!error && !items && <Loading text="Carregando sua lista…" />}
      {items && items.length === 0 && (
        <EmptyState title={tab ? `Nada em “${STATUS_LABELS[tab]}”` : "Sua lista está vazia"}
          text="Busque um título e adicione à biblioteca para ele aparecer aqui."
          action={<Link className="btn btn-primary" href="/buscar">Buscar títulos</Link>} />
      )}
      {items && items.length > 0 && (
        <div className="grid">
          {items.map((item) => {
            const percent = item.totalEpisodes > 0 ? (item.watchedEpisodes / item.totalEpisodes) * 100 : 0;
            return (
              <Link key={item.id} href={titleHref(item.mediaType, item.tmdbId)} className="card">
                <Poster src={item.posterUrl} name={item.name} />
                <div className="card-body">
                  <span className="badge">{CATEGORY_LABELS[item.category] || item.category}</span>
                  <div className="card-title" style={{ marginTop: 6 }}>{item.name}</div>
                  <div className="meta">
                    {item.year && <span>{item.year}</span>}
                    <span>{STATUS_LABELS[item.status]}</span>
                  </div>
                  {item.mediaType === "TV" && item.totalEpisodes > 0 && (
                    <>
                      <ProgressBar percent={percent} />
                      <span className="muted small">{item.watchedEpisodes}/{item.totalEpisodes} episódios</span>
                    </>
                  )}
                  {item.rating != null && <div style={{ marginTop: 4 }}><Stars value={item.rating} /></div>}
                </div>
              </Link>
            );
          })}
        </div>
      )}
    </>
  );
}
