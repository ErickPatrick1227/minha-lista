"use client";
import Link from "next/link";
import { useEffect, useState } from "react";
import { api } from "@/lib/api";
import type { CatalogItem, Category, LibraryEntry, Stats } from "@/lib/types";
import { CATEGORY_LABELS, titleHref } from "@/lib/types";

export function Poster({ src, name, className = "poster" }: { src: string | null; name: string; className?: string }) {
  const [failed, setFailed] = useState(false);
  if (!src || failed) return <div className={`${className} poster-fallback`} aria-label={name}><span>{name.slice(0, 1).toUpperCase()}</span></div>;
  // img simples de propósito: capa com fallback fácil, sem otimização do next/image
  // eslint-disable-next-line @next/next/no-img-element
  return <img className={className} src={src} alt={`Capa de ${name}`} loading="lazy" onError={() => setFailed(true)} />;
}

export function Loading({ text = "Carregando…" }: { text?: string }) {
  return <div className="state" role="status"><div className="spinner" aria-hidden="true" /><p>{text}</p></div>;
}
export function ErrorState({ message, onRetry }: { message: string; onRetry?: () => void }) {
  return <div className="state" role="alert"><p className="state-title">Ops!</p><p>{message}</p>
    {onRetry && <button className="btn btn-ghost" onClick={onRetry}>Tentar de novo</button>}</div>;
}
export function EmptyState({ title, text, action }: { title: string; text: string; action?: React.ReactNode }) {
  return <div className="state"><p className="state-title">{title}</p><p>{text}</p>{action}</div>;
}

export function Stars({ value, onChange, disabled }: { value: number | null; onChange?: (v: number) => void; disabled?: boolean }) {
  return (
    <div className="stars" role={onChange ? "radiogroup" : undefined} aria-label={value ? `Sua nota: ${value} de 5` : "Sem nota"}>
      {[1, 2, 3, 4, 5].map((n) => (
        <button key={n} type="button" disabled={!onChange || disabled}
          className={`star ${value && n <= value ? "star-on" : ""}`}
          aria-label={`${n} ${n === 1 ? "estrela" : "estrelas"}`}
          onClick={() => onChange?.(value === n ? 0 : n)}>★</button>
      ))}
    </div>
  );
}

export function ProgressBar({ percent }: { percent: number }) {
  const p = Math.max(0, Math.min(100, Math.round(percent || 0)));
  return <div className="progress" role="progressbar" aria-valuenow={p} aria-valuemin={0} aria-valuemax={100}>
    <div className="progress-fill" style={{ width: `${p}%` }} /></div>;
}

export function TitleGrid({ items }: { items: CatalogItem[] }) {
  return (
    <div className="grid">
      {items.map((item) => (
        <Link key={`${item.mediaType}-${item.tmdbId}`} href={titleHref(item.mediaType, item.tmdbId)} className="card">
          <Poster src={item.posterUrl} name={item.name} />
          <div className="card-body">
            <span className="badge">{CATEGORY_LABELS[item.category] || item.category}</span>
            <div className="card-title" style={{ marginTop: 6 }}>{item.name}</div>
            <div className="meta">
              {item.year && <span>{item.year}</span>}
              {item.voteAverage != null && item.voteAverage > 0 && <span className="vote">★ {item.voteAverage.toFixed(1)}</span>}
            </div>
          </div>
        </Link>
      ))}
    </div>
  );
}

export function Suggestions({ title = "Em alta esta semana", category = "" }:
  { title?: string; category?: Category | "" }) {
  const [items, setItems] = useState<CatalogItem[]>([]);
  useEffect(() => {
    let active = true;
    api.suggestions(category)
      .then((data) => { if (active) setItems(data); })
      .catch(() => { if (active) setItems([]); });
    return () => { active = false; };
  }, [category]);
  if (items.length === 0) return null;
  return (
    <>
      <h2>{title}</h2>
      <TitleGrid items={items} />
    </>
  );
}

function formatTime(minutes: number) {
  if (!minutes) return "0 min";
  const d = Math.floor(minutes / 1440), h = Math.floor((minutes % 1440) / 60), m = minutes % 60;
  if (d) return `${d}d ${h}h`;
  if (h) return `${h}h ${m ? `${m}min` : ""}`.trim();
  return `${m} min`;
}

function WatchedRow({ entry }: { entry: LibraryEntry }) {
  const progress = entry.mediaType === "TV" && entry.totalEpisodes > 0
    ? `${entry.watchedEpisodes} de ${entry.totalEpisodes} episódios`
    : entry.status === "COMPLETED" ? "Concluído" : "Assistindo";
  return (
    <Link href={titleHref(entry.mediaType, entry.tmdbId)} className="watched-card">
      <Poster src={entry.posterUrl} name={entry.name} />
      <div className="watched-info">
        <span className="badge">{CATEGORY_LABELS[entry.category] || entry.category}</span>
        <div className="card-title" style={{ marginTop: 6 }}>{entry.name}</div>
        <div className="meta">
          {entry.year && <span>{entry.year}</span>}
          <span>{progress}</span>
          {entry.rating ? <span className="vote">★ {entry.rating}</span> : null}
        </div>
      </div>
    </Link>
  );
}

export function WatchedSplit() {
  const [entries, setEntries] = useState<LibraryEntry[] | null>(null);
  useEffect(() => {
    api.library().then(setEntries).catch(() => setEntries([]));
  }, []);
  if (!entries) return null;
  const series = entries.filter((e) => e.mediaType === "TV" && (e.status === "COMPLETED" || e.watchedEpisodes > 0));
  const movies = entries.filter((e) => e.mediaType === "MOVIE" && e.status === "COMPLETED");
  return (
    <>
      <h2>Séries assistidas ({series.length})</h2>
      {series.length === 0
        ? <p className="muted">Nenhuma série assistida ainda. Tudo que tem temporada entra aqui: série, anime e dorama.</p>
        : <div className="watched-list">{series.map((e) => <WatchedRow key={e.id} entry={e} />)}</div>}
      <h2>Filmes assistidos ({movies.length})</h2>
      {movies.length === 0
        ? <p className="muted">Nenhum filme assistido ainda.</p>
        : <div className="watched-list">{movies.map((e) => <WatchedRow key={e.id} entry={e} />)}</div>}
    </>
  );
}

export function UserStats() {
  const [stats, setStats] = useState<Stats | null>(null);
  useEffect(() => {
    api.stats().then(setStats).catch(() => setStats(null));
  }, []);
  if (!stats) return null;
  return (
    <section className="stats" aria-label="Suas estatísticas">
      <div className="stat"><b>{stats.watchedEpisodes}</b><span>Episódios assistidos</span></div>
      <div className="stat"><b>{stats.watchedMovies}</b><span>Filmes assistidos</span></div>
      <div className="stat"><b>{formatTime(stats.totalMinutes)}</b><span>Tempo assistindo</span></div>
      <div className="stat"><b>{stats.titlesInLibrary}</b><span>Títulos na biblioteca</span></div>
      <div className="stat"><b>{stats.completedTitles}</b><span>Concluídos</span></div>
    </section>
  );
}
