"use client";
import { useParams } from "next/navigation";
import { useCallback, useEffect, useRef, useState } from "react";
import { api, errorMessage } from "@/lib/api";
import type { LibraryStatus, MediaType, Provider, SeasonDetail, TitleDetail } from "@/lib/types";
import { categoryLabel, STATUS_OPTIONS } from "@/lib/types";
import { BackButton, ErrorState, Loading, Poster, TitleGrid } from "@/components/ui";

const pad = (n: number) => String(n).padStart(2, "0");
const isFutureEpisode = (airDate: string | null) => {
  if (!airDate) return false;
  const today = new Date();
  const todayKey = `${today.getFullYear()}-${pad(today.getMonth() + 1)}-${pad(today.getDate())}`;
  return airDate.slice(0, 10) > todayKey;
};
const daysUntil = (airDate: string | null) => {
  if (!airDate) return null;
  const today = new Date(); today.setHours(0, 0, 0, 0);
  const target = new Date(`${airDate.slice(0, 10)}T00:00:00`);
  return Math.round((target.getTime() - today.getTime()) / 86400000);
};
const countdownLabel = (airDate: string | null) => {
  const d = daysUntil(airDate);
  if (d === null || d < 0) return null;
  if (d === 0) return "estreia hoje";
  if (d === 1) return "estreia amanhã · 1d";
  return `em ${d}d`;
};
const STATUSES = STATUS_OPTIONS;

function ProviderGroup({ title, providers }: { title: string; providers: Provider[] }) {
  if (!providers?.length) return null;
  return (
    <div className="provider-group">
      <strong className="small muted" style={{ textTransform: "uppercase", letterSpacing: ".05em" }}>{title}</strong>
      <div className="provider-row">
        {providers.map((p) => (
          <span className="provider" key={p.name}>
            {p.logoUrl && /* eslint-disable-next-line @next/next/no-img-element */ <img src={p.logoUrl} alt="" />}
            {p.name}
          </span>
        ))}
      </div>
    </div>
  );
}

export default function TitlePage() {
  const params = useParams<{ mediaType: string; tmdbId: string }>();
  const mediaType: MediaType = params.mediaType === "movie" ? "MOVIE" : "TV";
  const tmdbId = Number(params.tmdbId);

  const [title, setTitle] = useState<TitleDetail | null>(null);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [busy, setBusy] = useState(false);
  const [addStatus, setAddStatus] = useState<LibraryStatus>("WATCHING");
  const [openSeason, setOpenSeason] = useState<number | null>(null);
  const [seasonsData, setSeasonsData] = useState<Record<number, SeasonDetail>>({});
  const [loadingSeason, setLoadingSeason] = useState<number | null>(null);
  const [celebrate, setCelebrate] = useState(false);
  const celebrateRef = useRef<HTMLDivElement>(null);
  useEffect(() => {
    if (celebrate) celebrateRef.current?.scrollIntoView({ behavior: "smooth", block: "center" });
  }, [celebrate]);

  const load = useCallback(async () => {
    setError("");
    try { setTitle(await api.title(mediaType, tmdbId)); }
    catch (err) { setError(errorMessage(err)); }
  }, [mediaType, tmdbId]);
  useEffect(() => { load(); }, [load]);

  const library = title?.library ?? null;

  async function run(action: () => Promise<void>, ok?: string): Promise<boolean> {
    setBusy(true); setError(""); setNotice("");
    try { await action(); if (ok) setNotice(ok); return true; }
    catch (err) { setError(errorMessage(err)); return false; }
    finally { setBusy(false); }
  }

  // Garante entrada na biblioteca (adiciona como Assistindo se preciso) e devolve o id.
  async function ensureLibraryId(): Promise<number> {
    if (library) return library.id;
    const entry = await api.addToLibrary(tmdbId, mediaType, "WATCHING");
    setTitle((t) => (t ? { ...t, library: entry } : t));
    return entry.id;
  }

  async function toggleSeason(seasonNumber: number) {
    if (openSeason === seasonNumber) { setOpenSeason(null); return; }
    setOpenSeason(seasonNumber);
    if (!seasonsData[seasonNumber]) {
      setLoadingSeason(seasonNumber);
      try {
        const data = await api.season(tmdbId, seasonNumber);
        setSeasonsData((s) => ({ ...s, [seasonNumber]: data }));
      } catch (err) { setError(errorMessage(err)); }
      finally { setLoadingSeason(null); }
    }
  }

  async function refreshSeason(seasonNumber: number) {
    const data = await api.season(tmdbId, seasonNumber);
    setSeasonsData((s) => ({ ...s, [seasonNumber]: data }));
  }

  if (error && !title) return <ErrorState message={error} onRetry={load} />;
  if (!title) return <Loading text="Carregando título…" />;

  const providers = title.providers;
  const hasProviders = !!providers && [providers.flatrate, providers.free, providers.ads, providers.rent, providers.buy].some((g) => g?.length);

  return (
    <>
      <BackButton />
      {title.backdropUrl
        ? /* eslint-disable-next-line @next/next/no-img-element */ <img className="backdrop" src={title.backdropUrl} alt="" />
        : <div className="backdrop" aria-hidden="true" />}
      <div className="detail-head">
        <Poster src={title.posterUrl} name={title.name} />
        <div>
          <span className="badge">{categoryLabel(title.category, title.mediaType)}</span>
          <h1 style={{ margin: "8px 0 4px" }}>{title.name}</h1>
          <div className="meta" style={{ marginTop: 0 }}>
            {title.year && <span>{title.year}</span>}
            {title.voteAverage != null && title.voteAverage > 0 && <span className="vote">★ {title.voteAverage.toFixed(1)} no TMDB</span>}
            {mediaType === "TV" && title.numberOfSeasons != null && <span>{title.numberOfSeasons} temporada{title.numberOfSeasons === 1 ? "" : "s"}</span>}
            {mediaType === "TV" && title.numberOfEpisodes != null && <span>{title.numberOfEpisodes} episódios</span>}
            {title.runtimeMinutes != null && title.runtimeMinutes > 0 && <span>{title.runtimeMinutes} min{mediaType === "TV" ? "/ep" : ""}</span>}
          </div>
          {title.genres?.length > 0 && <div className="meta">{title.genres.map((g) => <span className="badge" key={g}>{g}</span>)}</div>}
        </div>
      </div>

      {celebrate && (
        <div className="celebrate" role="status" ref={celebrateRef} onClick={() => setCelebrate(false)}>
          <div className="confetti" aria-hidden="true">
            {Array.from({ length: 40 }).map((_, i) => (
              <span key={i} style={{ left: `${(i * 37) % 100}%`, animationDelay: `${(i % 10) * 0.12}s`, background: ["#f43f5e","#f59e0b","#22c55e","#3b82f6","#a855f7"][i % 5] }} />
            ))}
          </div>
          <p className="celebrate-title">🎉 Isso é tudo!</p>
          <p className="muted">Você concluiu {title.name}. Toque para fechar.</p>
        </div>
      )}
      {error && <div className="alert" role="alert" style={{ marginTop: 16 }}>{error}</div>}
      {notice && <div className="alert alert-ok" role="status" style={{ marginTop: 16 }}>{notice}</div>}

      {title.overview && <p style={{ lineHeight: 1.65 }}>{title.overview}</p>}
      {title.nextEpisode && (
        <p className="muted">Próximo episódio: <strong style={{ color: "var(--text)" }}>
          S{pad(title.nextEpisode.seasonNumber)}E{pad(title.nextEpisode.episodeNumber)}</strong>
          {title.nextEpisode.name ? ` — ${title.nextEpisode.name}` : ""}</p>
      )}

      <section aria-label="Sua biblioteca">
        <div className="actions">
          {library ? (
            <>
              <label className="small muted" htmlFor="status">Status</label>
              <select id="status" className="input" value={library.status} disabled={busy}
                onChange={(e) => {
                  const next = e.target.value as LibraryStatus;
                  if (next === "COMPLETED" && library.status !== "COMPLETED"
                      && !window.confirm(`Marcar “${title.name}” como concluído? Todas as temporadas e episódios serão marcados como assistidos.`)) return;
                  if (library.status === "COMPLETED" && next !== "COMPLETED"
                      && !window.confirm(`Sair de concluído em “${title.name}”? Todos os episódios serão desmarcados e você volta para o primeiro episódio.`)) return;
                  run(async () => {
                    const updated = await api.updateLibrary(library.id, { status: next });
                    setSeasonsData({});
                    await load();
                    if (updated.status === "COMPLETED") setCelebrate(true);
                  }, "Status atualizado.");
                }}>
                {STATUSES.map(([value, label]) => <option key={value} value={value}>{label}</option>)}
              </select>
              <button className="btn btn-danger btn-sm" disabled={busy}
                onClick={() => {
                  if (!window.confirm(`Remover “${title.name}” da sua biblioteca? Episódios marcados serão perdidos.`)) return;
                  run(async () => {
                    await api.removeFromLibrary(library.id);
                    setSeasonsData({});
                    await load();
                  }, "Removido da sua biblioteca.");
                }}>Remover da biblioteca</button>
            </>
          ) : (
            <>
              <label className="small muted" htmlFor="add-status">Adicionar como</label>
              <select id="add-status" className="input" value={addStatus} disabled={busy}
                onChange={(e) => setAddStatus(e.target.value as LibraryStatus)}>
                {STATUSES.map(([value, label]) => <option key={value} value={value}>{label}</option>)}
              </select>
              <button className="btn btn-primary" disabled={busy}
                onClick={() => {
                  if (addStatus === "COMPLETED"
                      && !window.confirm(`Adicionar “${title.name}” como concluído? Todas as temporadas e episódios serão marcados como assistidos.`)) return;
                  run(async () => {
                    await api.addToLibrary(tmdbId, mediaType, addStatus);
                    setSeasonsData({});
                    await load();
                    if (addStatus === "COMPLETED") setCelebrate(true);
                  }, "Adicionado à sua biblioteca!");
                }}>+ Adicionar à biblioteca</button>
            </>
          )}
        </div>

        <div className="actions" style={{ marginTop: 0 }}>
          {!library && mediaType === "TV" && <span className="small muted">Ou marque um episódio abaixo que ele entra na sua lista automaticamente.</span>}
          {library && mediaType === "TV" && library.totalEpisodes > 0 && (
            <span className="small muted">{Math.min(library.watchedEpisodes, library.totalEpisodes)}/{library.totalEpisodes} episódios assistidos</span>
          )}
          {library && <button className="btn btn-sm" disabled={busy} onClick={() => run(async () => {
            const updated = await api.updateLibrary(library.id, { favorite: !library.favorite });
            setTitle((x) => (x ? { ...x, library: updated } : x));
          }, library.favorite ? "Removido dos favoritos." : "Adicionado aos favoritos!")}>{library.favorite ? "★ Favorito" : "☆ Favoritar"}</button>}
          <button className="btn btn-sm" disabled={busy} onClick={() => run(async () => {
            const lists = await api.lists();
            if (!lists.length) throw new Error("Crie uma lista primeiro em Início → Minhas listas.");
            const names = lists.map((l, i) => `${i + 1}. ${l.name}`).join("\n");
            const choice = window.prompt(`Adicionar a qual lista? Digite o número:\n${names}`);
            const list = lists[Number(choice) - 1];
            if (!list) throw new Error("Lista não escolhida.");
            await api.addToList(list.id, tmdbId, mediaType);
          }, "Adicionado à lista!")}>Adicionar a uma lista</button>
          {mediaType === "MOVIE" && library && library.status !== "COMPLETED" && (
            <span className="small muted">Já assistiu? Mude o status para “Concluído”.</span>
          )}
        </div>
      </section>

      {mediaType === "TV" && title.seasons?.length > 0 && (
        <section aria-label="Temporadas e episódios">
          <h2>Temporadas</h2>
          {title.seasons.map((season) => {
            const data = seasonsData[season.seasonNumber];
            const open = openSeason === season.seasonNumber;
            const lastDatedAired = data?.episodes.filter((e) => e.airDate && !isFutureEpisode(e.airDate))
              .reduce((m, e) => Math.max(m, e.episodeNumber), 0) ?? 0;
            const isUnreleased = (e: { airDate: string | null; episodeNumber: number }) =>
              isFutureEpisode(e.airDate) || (!e.airDate && lastDatedAired > 0 && e.episodeNumber > lastDatedAired
                && title.status !== "Ended" && title.status !== "Canceled");
            const airedEpisodes = data?.episodes.filter((e) => !isUnreleased(e));
            const allWatched = (season.episodeCount > 0 && season.watchedCount >= season.episodeCount)
              || (!!airedEpisodes?.length && airedEpisodes.every((e) => e.watched));
            return (
              <div className="season" key={season.seasonNumber}>
                <div style={{ display: "flex", alignItems: "center" }}>
                  <button className="season-head" style={{ flex: 1 }} aria-expanded={open}
                    onClick={() => toggleSeason(season.seasonNumber)}>
                    <span style={{ display: "flex", alignItems: "center", gap: 10 }}>
                      <span className={`season-check ${season.episodeCount > 0 && season.watchedCount >= season.episodeCount ? "season-check-done" : ""}`}
                        aria-label={season.episodeCount > 0 && season.watchedCount >= season.episodeCount ? "Temporada assistida por completo" : "Temporada não concluída"}>
                        {season.episodeCount > 0 && season.watchedCount >= season.episodeCount ? "✓" : ""}
                      </span>
                      <span>{season.name || `Temporada ${season.seasonNumber}`}
                        <span className="muted small" style={{ fontWeight: 400 }}> · {Math.min(season.watchedCount, season.episodeCount)}/{season.episodeCount} episódios</span></span>
                    </span>
                    <span aria-hidden="true">{open ? "▾" : "▸"}</span>
                  </button>
                  <button className="btn btn-ghost btn-sm" style={{ marginRight: 12 }} disabled={busy}
                    onClick={() => run(async () => {
                      const id = await ensureLibraryId();
                      await api.setSeasonWatched(id, season.seasonNumber, !allWatched);
                      if (open || data) await refreshSeason(season.seasonNumber);
                      const fresh = await api.title(mediaType, tmdbId);
                      setTitle(fresh);
                      if (!allWatched && fresh.library && fresh.library.totalEpisodes > 0
                          && fresh.library.watchedEpisodes >= fresh.library.totalEpisodes) setCelebrate(true);
                    }, allWatched ? "Temporada desmarcada." : "Temporada inteira marcada como assistida!")}>
                    {allWatched ? "Desmarcar temporada" : "Marcar temporada inteira"}
                  </button>
                </div>
                {open && loadingSeason === season.seasonNumber && <Loading text="Carregando episódios…" />}
                {open && data && data.episodes.map((ep) => {
                  const future = isUnreleased(ep) && !ep.watched;
                  return (
                  <div className={`episode ${ep.watched ? "episode-watched" : ""} ${future ? "episode-future" : ""}`} key={ep.episodeNumber}>
                    <input type="checkbox" checked={ep.watched} disabled={busy || future}
                      title={future ? "Esse episódio ainda não estreou" : undefined}
                      aria-label={`Marcar S${pad(season.seasonNumber)}E${pad(ep.episodeNumber)} como assistido`}
                      onChange={(e) => {
                        const watched = e.target.checked;
                        setSeasonsData((s) => ({ ...s, [season.seasonNumber]: {
                          ...data, episodes: data.episodes.map((x) => x.episodeNumber === ep.episodeNumber ? { ...x, watched } : x),
                        } }));
                        const previousUnwatched = watched && data.episodes.some((x) => x.episodeNumber < ep.episodeNumber && !x.watched);
                        const markPrevious = previousUnwatched
                          ? window.confirm("Você já assistiu os episódios anteriores também? Toque em OK para marcar todos até este, ou Cancelar para marcar só este.")
                          : false;
                        if (markPrevious) {
                          setSeasonsData((s) => ({ ...s, [season.seasonNumber]: {
                            ...data, episodes: data.episodes.map((x) => x.episodeNumber <= ep.episodeNumber ? { ...x, watched: true } : x),
                          } }));
                        }
                        run(async () => {
                          const id = await ensureLibraryId();
                          if (markPrevious) await api.markWatchedUpTo(id, season.seasonNumber, ep.episodeNumber);
                          else await api.setEpisodeWatched(id, season.seasonNumber, ep.episodeNumber, watched);
                          if (markPrevious) await refreshSeason(season.seasonNumber);
                          const fresh = await api.title(mediaType, tmdbId);
                          setTitle(fresh);
                          if (watched && fresh.library && fresh.library.totalEpisodes > 0
                              && fresh.library.watchedEpisodes >= fresh.library.totalEpisodes) setCelebrate(true);
                        }).then((ok) => { if (!ok) refreshSeason(season.seasonNumber).catch(() => {}); });
                      }} />
                    {ep.stillUrl && /* eslint-disable-next-line @next/next/no-img-element */ <img src={ep.stillUrl} alt="" loading="lazy" />}
                    <div>
                      <div className="ep-name"><strong>S{pad(season.seasonNumber)}E{pad(ep.episodeNumber)}</strong>{ep.name ? ` · ${ep.name}` : ""}</div>
                      <div className="muted small">
                        {ep.airDate && new Date(`${ep.airDate.slice(0, 10)}T00:00:00`).toLocaleDateString("pt-BR")}
                        {ep.runtimeMinutes ? ` · ${ep.runtimeMinutes} min` : ""}
                        {future && <> · <span className="badge badge-soon">{countdownLabel(ep.airDate) || "Ainda não estreou"}</span></>}
                        {!ep.airDate && !ep.watched && <> · <span className="badge badge-soon">Em breve</span></>}
                      </div>
                      {ep.overview && <p className="muted small" style={{ lineHeight: 1.55, margin: "6px 0 0" }}>{ep.overview}</p>}
                    </div>
                  </div>
                  );
                })}
                {open && data && data.episodes.length === 0 && <p className="muted" style={{ padding: "0 16px 16px" }}>Nenhum episódio listado nesta temporada ainda.</p>}
              </div>
            );
          })}
        </section>
      )}

      <section aria-label="Onde assistir no Brasil">
        <h2>Onde assistir no Brasil</h2>
        {hasProviders ? (
          <>
            <ProviderGroup title="Assinatura" providers={providers!.flatrate} />
            <ProviderGroup title="Grátis" providers={[...(providers!.free || []), ...(providers!.ads || [])]} />
            <ProviderGroup title="Aluguel" providers={providers!.rent} />
            <ProviderGroup title="Compra" providers={providers!.buy} />
            {providers!.link && <p className="small"><a href={providers!.link} target="_blank" rel="noreferrer" style={{ color: "var(--accent2)", fontWeight: 600 }}>Ver disponibilidade completa ↗</a></p>}
          </>
        ) : (
          <p className="muted">Sem plataforma oficial confirmada no Brasil no momento.</p>
        )}
        <p className="muted small">Dados de disponibilidade: JustWatch.</p>
      </section>

      {title.trailerUrl && <p><a className="btn btn-primary" href={title.trailerUrl} target="_blank" rel="noreferrer">▶ Ver trailer</a></p>}
      {!!title.cast?.length && (<section><h2>Elenco</h2><div className="actions">
        {title.cast.map((c, i) => <span key={i} className="badge">{c.name}{c.character ? ` · ${c.character}` : ""}</span>)}
      </div></section>)}
      {!!title.collection?.items?.length && (<section>
        <h2>{title.collection.name ? `Franquia: ${title.collection.name}` : "Continuidade"}</h2>
        <p className="muted small">Os outros filmes dessa franquia, em ordem de lançamento.</p>
        <TitleGrid items={title.collection.items} small />
      </section>)}
      {!!title.similar?.length && (<section><h2>Parecidos com esse</h2>
        <TitleGrid items={title.similar} small />
      </section>)}
    </>
  );
}
