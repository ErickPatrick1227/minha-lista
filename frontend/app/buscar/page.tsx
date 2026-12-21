"use client";
import { useEffect, useRef, useState } from "react";
import { api, errorMessage } from "@/lib/api";
import type { CatalogItem, Category } from "@/lib/types";
import { EmptyState, ErrorState, Loading, Suggestions, TitleGrid } from "@/components/ui";

const FILTERS: { value: Category | ""; label: string }[] = [
  { value: "", label: "Todos" }, { value: "SERIE", label: "Séries" },
  { value: "FILME", label: "Filmes" }, { value: "ANIME", label: "Animes" },
  { value: "DORAMA", label: "Doramas" },
];

export default function BuscarPage() {
  const [query, setQuery] = useState("");
  const [category, setCategory] = useState<Category | "">("");
  const [sort, setSort] = useState<"relevancia" | "antigos" | "novos">("relevancia");
  const [results, setResults] = useState<CatalogItem[] | null>(null);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);
  const seq = useRef(0);

  useEffect(() => {
    const saved = sessionStorage.getItem("busca");
    if (saved) {
      try {
        const { q, c, s: so } = JSON.parse(saved);
        if (q) setQuery(q);
        if (c) setCategory(c);
        if (so) setSort(so);
      } catch {}
    }
  }, []);

  const restored = useRef(false);
  useEffect(() => {
    if (!restored.current) { restored.current = true; return; }
    sessionStorage.setItem("busca", JSON.stringify({ q: query, c: category, s: sort }));
  }, [query, category, sort]);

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

      {results && results.length > 1 && (
        <div className="chips" role="tablist" aria-label="Ordenar resultados">
          {([["relevancia", "Relevância"], ["antigos", "Ordem cronológica"], ["novos", "Mais recentes"]] as const).map(([v, label]) => (
            <button key={v} role="tab" aria-selected={sort === v}
              className={`chip ${sort === v ? "chip-active" : ""}`}
              onClick={() => setSort(v)}>{label}</button>
          ))}
        </div>
      )}
      {!query.trim() && <Suggestions title="Sugestões para começar" category={category} />}
      {loading && <Loading text="Buscando…" />}
      {!loading && error && <ErrorState message={error} />}
      {!loading && !error && results && results.length === 0 && (
        <EmptyState title="Nada encontrado" text={`Não achamos nada para “${query.trim()}”${category ? " nessa categoria" : ""}. Confira a escrita ou tente outro filtro.`} />
      )}
      {!loading && results && results.length > 0 && <TitleGrid items={sort === "relevancia" ? results : [...results].sort((a, b) => {
        const ya = a.year ?? (sort === "antigos" ? 9999 : 0);
        const yb = b.year ?? (sort === "antigos" ? 9999 : 0);
        return sort === "antigos" ? ya - yb : yb - ya;
      })} />}
    </>
  );
}
