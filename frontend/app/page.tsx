"use client";
import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import { api, errorMessage } from "@/lib/api";
import type { ContinueWatching, Stats } from "@/lib/types";
import { CATEGORY_LABELS, titleHref } from "@/lib/types";
import { EmptyState, ErrorState, Loading, Poster, ProgressBar, Suggestions } from "@/components/ui";

const pad = (n: number) => String(n).padStart(2, "0");
function formatTime(minutes: number) {
  if (!minutes) return "0 min";
  const d = Math.floor(minutes / 1440), h = Math.floor((minutes % 1440) / 60), m = minutes % 60;
  if (d) return `${d}d ${h}h`;
  if (h) return `${h}h ${m ? `${m}min` : ""}`.trim();
  return `${m} min`;
}

export default function HomePage() {
  const [stats, setStats] = useState<Stats | null>(null);
  const [items, setItems] = useState<ContinueWatching[] | null>(null);
  const [error, setError] = useState("");
  const [marking, setMarking] = useState<number | null>(null);

  const load = useCallback(async () => {
    setError("");
    try {
      const [s, c] = await Promise.all([api.stats(), api.continueWatching()]);
      setStats(s); setItems(c);
    } catch (err) { setError(errorMessage(err)); }
  }, []);
  useEffect(() => { load(); }, [load]);

  async function markWatched(item: ContinueWatching) {
    setMarking(item.libraryEntryId); setError("");
    try {
      await api.setEpisodeWatched(item.libraryEntryId, item.nextSeason, item.nextEpisode, true);
      await load(); // recarrega para avançar ao próximo episódio
    } catch (err) { setError(errorMessage(err)); }
    finally { setMarking(null); }
  }

  if (error && !items) return <ErrorState message={error} onRetry={load} />;
  if (!stats || !items) return <Loading text="Carregando seu início…" />;

  return (
    <>
      <h1>Início</h1>
      {error && <div className="alert" role="alert">{error}</div>}
      <section className="stats" aria-label="Suas estatísticas">
        <div className="stat"><b>{stats.watchedEpisodes}</b><span>Episódios assistidos</span></div>
        <div className="stat"><b>{stats.watchedMovies}</b><span>Filmes assistidos</span></div>
        <div className="stat"><b>{formatTime(stats.totalMinutes)}</b><span>Tempo assistindo</span></div>
        <div className="stat"><b>{stats.titlesInLibrary}</b><span>Títulos na biblioteca</span></div>
        <div className="stat"><b>{stats.completedTitles}</b><span>Concluídos</span></div>
      </section>

      <h2>Continuar assistindo</h2>
      {items.length === 0 ? (
        <EmptyState title="Nada por aqui ainda"
          text="Quando você adicionar uma série e marcar episódios, o próximo aparece aqui para você continuar de onde parou."
          action={<Link className="btn btn-primary" href="/buscar">Buscar algo para assistir</Link>} />
      ) : (
        <div className="continue-list">
          {items.map((item) => (
            <article className="continue-card" key={item.libraryEntryId}>
              <Link href={titleHref(item.mediaType, item.tmdbId)} aria-label={`Abrir ${item.name}`}>
                <Poster src={item.posterUrl} name={item.name} />
              </Link>
              <div className="continue-main">
                <span className="badge">{CATEGORY_LABELS[item.category] || item.category}</span>
                <div className="card-title" style={{ marginTop: 6 }}>
                  <Link href={titleHref(item.mediaType, item.tmdbId)}>{item.name}</Link>
                </div>
                <p className="muted small" style={{ margin: "4px 0 0" }}>
                  Próximo: <strong style={{ color: "var(--text)" }}>S{pad(item.nextSeason)}E{pad(item.nextEpisode)}</strong>
                  {" · "}{item.watchedEpisodes}/{item.totalEpisodes} episódios
                </p>
                <ProgressBar percent={item.progressPercent} />
                <button className="btn btn-primary btn-sm" disabled={marking === item.libraryEntryId}
                  onClick={() => markWatched(item)}>
                  {marking === item.libraryEntryId ? "Marcando…" : `✓ Marcar S${pad(item.nextSeason)}E${pad(item.nextEpisode)} como assistido`}
                </button>
              </div>
            </article>
          ))}
        </div>
      )}
      <Suggestions />
    </>
  );
}
