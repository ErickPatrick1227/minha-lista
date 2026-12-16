"use client";
import Link from "next/link";
import { useEffect, useRef, useState } from "react";
import { api, errorMessage } from "@/lib/api";
import type { CatalogItem, Category } from "@/lib/types";
import { CATEGORY_LABELS, titleHref } from "@/lib/types";
import { EmptyState, ErrorState, Loading, Poster } from "@/components/ui";

const FILTERS: { value: Category | ""; label: string }[] = [
  { value: "", label: "Todos" }, { value: "SERIE", label: "Séries" },
  { value: "FILME", label: "Filmes" }, { value: "ANIME", label: "Animes" },
  { value: "DORAMA", label: "Doramas" },
];

export default function BuscarPage() {
  const [query, setQuery] = useState("");
  const [category, setCategory] = useState<Category | "">("");
  const [results, setResults] = useState<CatalogItem[] | null>(null);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);
  const seq = useRef(0);

  useEffect(() => {
    const q = query.trim();
    if (!q) { setResults(null); setError(""); setLoading(false); return; }
    setLoading(true);
    const mine = ++seq.current;
    const timer = setTimeout(async () => {
      try {
        const data = await api.search(q, category);
        if (seq.current === mine) { setResults(data); setError(""); }
      } catch (err) { if (seq.current === mine) setError(errorMessage(err)); }
      finally { if (seq.current === mine) setLoading(false); }
    }, 400);
    return () => clearTimeout(timer);
  }, [query, category]);

  return (
    <>
      <h1>Buscar</h1>
      <div className="search-row">
        <input className="input" type="search" value={query} autoFocus
          onChange={(e) => setQuery(e.target.value)}
          placeholder="Busque por série, filme, anime…" aria-label="Buscar título" />
      </div>
      <div className="chips" role="tablist" aria-label="Filtrar por categoria">
        {FILTERS.map((f) => (
          <button key={f.label} role="tab" aria-selected={category === f.value}
            className={`chip ${category === f.value ? "chip-active" : ""}`}
            onClick={() => setCategory(f.value)}>{f.label}</button>
        ))}
      </div>

      {!query.trim() && <EmptyState title="O que você quer assistir?" text="Digite um nome acima para buscar no catálogo. Depois é só tocar no card para ver detalhes e adicionar à sua lista." />}
      {loading && <Loading text="Buscando…" />}
      {!loading && error && <ErrorState message={error} />}
      {!loading && !error && results && results.length === 0 && (
        <EmptyState title="Nada encontrado" text={`Não achamos nada para “${query.trim()}”${category ? " nessa categoria" : ""}. Confira a escrita ou tente outro filtro.`} />
      )}
      {!loading && results && results.length > 0 && (
        <div className="grid">
          {results.map((item) => (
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
      )}
    </>
  );
}
