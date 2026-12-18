"use client";
import { useCallback, useEffect, useState } from "react";
import { api, errorMessage } from "@/lib/api";
import type { CatalogItem } from "@/lib/types";
import { EmptyState, ErrorState, Loading, TitleGrid } from "@/components/ui";

export default function Page() {
  const [items, setItems] = useState<CatalogItem[] | null>(null);
  const [error, setError] = useState("");
  const load = useCallback(async () => {
    setError("");
    try { setItems(await api.recommendations()); }
    catch (e) { setError(errorMessage(e)); }
  }, []);
  useEffect(() => { load(); }, [load]);
  return (
    <>
      <h1>Pra você</h1>
      <p className="muted">Parecidos com os títulos mais recentes da sua biblioteca, sem repetir o que você já tem.</p>
      {error && <ErrorState message={error} onRetry={load} />}
      {!error && !items && <Loading text="Buscando recomendações…" />}
      {items && items.length === 0 && (
        <EmptyState title="Sem recomendações ainda"
          text="Adicione alguns títulos à sua biblioteca que a gente sugere parecidos aqui." />
      )}
      {items && items.length > 0 && <TitleGrid items={items} />}
    </>
  );
}
