"use client";
import Link from "next/link";
import { useCallback, useEffect, useState } from "react";
import { api, errorMessage } from "@/lib/api";
import type { CustomList } from "@/lib/types";
import { titleHref } from "@/lib/types";
import { EmptyState, ErrorState, Loading, Poster } from "@/components/ui";
export default function Page() {
  const [lists, setLists] = useState<CustomList[] | null>(null);
  const [name, setName] = useState("");
  const [error, setError] = useState("");
  const load = useCallback(async () => { try { setLists(await api.lists()); } catch (e) { setError(errorMessage(e)); } }, []);
  useEffect(() => { load(); }, [load]);
  return (<><h1>Minhas listas</h1><p className="muted">Listas suas, tipo “pra ver no fim de semana”. Pra adicionar um título, abra ele e use “Adicionar a uma lista”.</p>
    <div className="actions"><input className="input" placeholder="Nome da nova lista" value={name} onChange={e => setName(e.target.value)} />
    <button className="btn btn-primary" disabled={!name.trim()} onClick={async () => { await api.createList(name.trim()); setName(""); load(); }}>Criar lista</button></div>
    {error && <ErrorState message={error} onRetry={load} />}
    {!error && !lists && <Loading />}
    {lists && lists.length === 0 && <EmptyState title="Nenhuma lista ainda" text="Crie a primeira lista acima." />}
    {lists?.map(list => (<section key={list.id}><h2>{list.name} ({list.items.length})</h2>
      <button className="btn btn-danger btn-sm" onClick={async () => { if (window.confirm(`Apagar a lista “${list.name}”? Os títulos continuam na sua biblioteca.`)) { await api.deleteList(list.id); load(); } }}>Apagar lista</button>
      <div className="continue-list">{list.items.map(i => (
        <article className="continue-card" key={i.id}>
          <Link href={titleHref(i.mediaType, i.tmdbId)}><Poster src={i.posterUrl} name={i.name} /></Link>
          <div className="continue-main"><div className="card-title"><Link href={titleHref(i.mediaType, i.tmdbId)}>{i.name}</Link></div>
          <p className="muted small">{i.mediaType === "MOVIE" ? (i.status === "COMPLETED" ? "Concluído" : "Filme") : `${Math.min(i.watchedEpisodes, i.totalEpisodes)}/${i.totalEpisodes} episódios`}</p>
          <button className="btn btn-sm" onClick={async () => { await api.removeFromList(list.id, i.tmdbId, i.mediaType); load(); }}>Tirar da lista</button></div>
        </article>))}</div></section>))}</>);
}
