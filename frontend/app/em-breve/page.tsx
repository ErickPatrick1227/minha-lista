"use client";
import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import { api, errorMessage } from "@/lib/api";
import type { UpcomingItem } from "@/lib/types";
import { CATEGORY_LABELS, categoryLabel, titleHref } from "@/lib/types";
import { EmptyState, ErrorState, Loading, Poster } from "@/components/ui";

const pad = (n: number) => String(n).padStart(2, "0");

function countdownLabel(iso: string): string | null {
  const date = new Date(`${iso.slice(0, 10)}T00:00:00`);
  if (Number.isNaN(date.getTime())) return null;
  const today = new Date(); today.setHours(0, 0, 0, 0);
  const days = Math.round((date.getTime() - today.getTime()) / 86400000);
  if (days < 0) return null;
  if (days === 0) return "hoje";
  if (days === 1) return "amanhã";
  return `faltam ${days} dias`;
}
function formatDate(iso: string) {
  const date = new Date(`${iso.slice(0, 10)}T00:00:00`);
  return Number.isNaN(date.getTime()) ? iso : date.toLocaleDateString("pt-BR", { day: "2-digit", month: "long", year: "numeric" });
}

export default function EmBrevePage() {
  const [items, setItems] = useState<UpcomingItem[] | null>(null);
  const [error, setError] = useState("");
  const load = useCallback(async () => {
    setError("");
    try { setItems(await api.upcoming()); } catch (err) { setError(errorMessage(err)); }
  }, []);
  useEffect(() => { load(); }, [load]);

  return (
    <>
      <h1>Em breve</h1>
      <p className="muted">Próximos lançamentos dos títulos da sua lista. A contagem é para o lançamento oficial no Brasil.</p>
      {error && <ErrorState message={error} onRetry={load} />}
      {!error && !items && <Loading text="Carregando lançamentos…" />}
      {items && items.length === 0 && (
        <EmptyState title="Nenhum lançamento à vista"
          text="Quando um título da sua lista tiver episódio ou estreia chegando, ele aparece aqui."
          action={<Link className="btn btn-primary" href="/buscar">Buscar títulos</Link>} />
      )}
      {items && items.length > 0 && (
        <div className="upcoming-list">
          {items.map((item, i) => {
            const confirmed = item.confirmedInBrazil && !!item.brazilReleaseDate;
            const countdown = confirmed ? countdownLabel(item.brazilReleaseDate!) : null;
            return (
              <article className="upcoming-card" key={`${item.libraryEntryId}-${i}`}>
                <Link href={titleHref(item.mediaType, item.tmdbId)} aria-label={`Abrir ${item.name}`}>
                  <Poster src={item.posterUrl} name={item.name} />
                </Link>
                <div className="continue-main">
                  <span className="badge">{categoryLabel(item.category, item.mediaType)}</span>
                  <div className="card-title" style={{ marginTop: 6 }}>
                    <Link href={titleHref(item.mediaType, item.tmdbId)}>{item.name}</Link>
                  </div>
                  {(item.seasonNumber != null || item.episodeName) && (
                    <p className="muted small" style={{ margin: "4px 0" }}>
                      {item.seasonNumber != null && item.episodeNumber != null && <>S{pad(item.seasonNumber)}E{pad(item.episodeNumber)}{item.episodeName ? " · " : ""}</>}
                      {item.episodeName}
                    </p>
                  )}
                  {confirmed ? (
                    <>
                      <p style={{ margin: "6px 0 2px" }}>
                        {formatDate(item.brazilReleaseDate!)}
                        {countdown && <> · <span className="countdown">{countdown}</span></>}
                      </p>
                      <p className="muted small" style={{ margin: 0 }}>
                        <span className="platform">
                          {item.platformLogoUrl && /* eslint-disable-next-line @next/next/no-img-element */ <img src={item.platformLogoUrl} alt="" />}
                          {item.platformName || "Cinema"}
                        </span>
                        {" "}· lançamento oficial no Brasil
                      </p>
                    </>
                  ) : (
                    <p style={{ margin: "6px 0 0" }}><span className="badge badge-soon">Em breve</span></p>
                  )}
                </div>
              </article>
            );
          })}
        </div>
      )}
    </>
  );
}
