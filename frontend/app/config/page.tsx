"use client";
import { useRouter } from "next/navigation";
import { useCallback, useEffect, useState } from "react";
import { api, clearToken, errorMessage } from "@/lib/api";
import type { User } from "@/lib/types";
import { ErrorState, Loading, MonthlyStats, UserStats, WatchedSplit } from "@/components/ui";

export default function ConfigPage() {
  const router = useRouter();
  const [user, setUser] = useState<User | null>(null);
  const [error, setError] = useState("");
  const [notice, setNotice] = useState("");
  const [exporting, setExporting] = useState(false);
  // 0 = fechado, 1 = explicação, 2 = digitar APAGAR
  const [deleteStep, setDeleteStep] = useState<0 | 1 | 2>(0);
  const [confirmation, setConfirmation] = useState("");
  const [deleting, setDeleting] = useState(false);
  const [statsKey, setStatsKey] = useState(0);

  const load = useCallback(async () => {
    setError("");
    try { setUser(await api.me()); } catch (err) { setError(errorMessage(err)); }
  }, []);
  useEffect(() => { load(); }, [load]);

  function logout() { clearToken(); router.replace("/login"); }
  function closeDelete() { setDeleteStep(0); setConfirmation(""); }

  async function exportCsv() {
    setExporting(true); setError(""); setNotice("");
    try { await api.exportCsv(); setNotice("Arquivo CSV baixado. Guarde bem esse backup."); }
    catch (err) { setError(errorMessage(err)); }
    finally { setExporting(false); }
  }

  async function deleteAll() {
    if (confirmation !== "APAGAR") return;
    setDeleting(true); setError("");
    try {
      await api.deleteAccountData();
      closeDelete();
      setStatsKey((k) => k + 1);
      setNotice("Todos os seus dados foram apagados: biblioteca, episódios marcados, listas, notificações e estatísticas.");
    } catch (err) { setError(errorMessage(err)); closeDelete(); }
    finally { setDeleting(false); }
  }

  if (error && !user) return <ErrorState message={error} onRetry={load} />;
  if (!user) return <Loading text="Carregando suas configurações…" />;

  return (
    <>
      <h1>Configurações</h1>
      {error && <div className="alert" role="alert">{error}</div>}
      {notice && <div className="alert alert-ok" role="status">{notice}</div>}

      <h2>Suas estatísticas</h2>
      <UserStats key={`stats-${statsKey}`} />
      <MonthlyStats key={`monthly-${statsKey}`} />
      <WatchedSplit key={`watched-${statsKey}`} />

      <section className="panel">
        <h2 style={{ marginTop: 0 }}>Sua conta</h2>
        <p style={{ margin: "4px 0" }}><strong>{user.name}</strong></p>
        <p className="muted" style={{ margin: "4px 0 16px" }}>{user.email}</p>
        <div className="row">
          <button className="btn btn-ghost" onClick={exportCsv} disabled={exporting}>
            {exporting ? "Exportando…" : "⬇ Exportar minha lista (CSV)"}
          </button>
          <button className="btn" onClick={logout}>Sair da conta</button>
        </div>
      </section>

      <section className="panel panel-danger">
        <h2 style={{ marginTop: 0 }}>Apagar todos os meus dados</h2>
        <p className="muted">Remove sua biblioteca inteira, episódios marcados, listas personalizadas, notificações e estatísticas. Não tem como desfazer — considere exportar o CSV antes.</p>
        <button className="btn btn-danger" onClick={() => setDeleteStep(1)}>Apagar todos os meus dados</button>
      </section>

      {deleteStep === 1 && (
        <div className="modal-backdrop" role="dialog" aria-modal="true" aria-labelledby="del-title">
          <div className="modal">
            <h2 id="del-title" style={{ marginTop: 0 }}>Tem certeza?</h2>
            <p>Você está prestes a apagar <strong>todos os seus dados</strong>. Será perdido, sem como desfazer:</p>
            <ul>
              <li>toda a sua biblioteca (séries, filmes, animes e doramas);</li>
              <li>todos os episódios marcados como assistidos;</li>
              <li>suas listas personalizadas e notificações;</li>
              <li>suas estatísticas de tempo e progresso.</li>
            </ul>
            <p className="muted small">Sua conta continua existindo, mas vazia, como se você tivesse acabado de se cadastrar.</p>
            <div className="modal-actions">
              <button className="btn btn-ghost" onClick={closeDelete}>Cancelar, manter tudo</button>
              <button className="btn btn-danger" onClick={() => setDeleteStep(2)}>Continuar</button>
            </div>
          </div>
        </div>
      )}

      {deleteStep === 2 && (
        <div className="modal-backdrop" role="dialog" aria-modal="true" aria-labelledby="del2-title">
          <div className="modal">
            <h2 id="del2-title" style={{ marginTop: 0 }}>Última confirmação</h2>
            <p>Para apagar tudo de verdade, digite <strong>APAGAR</strong> no campo abaixo. Isso não tem volta.</p>
            <div className="field">
              <label htmlFor="confirm-delete">Digite APAGAR para confirmar</label>
              <input id="confirm-delete" className="input" value={confirmation} autoFocus autoComplete="off"
                onChange={(e) => setConfirmation(e.target.value)} placeholder="APAGAR" />
            </div>
            <div className="modal-actions">
              <button className="btn btn-ghost" onClick={closeDelete} disabled={deleting}>Cancelar, manter tudo</button>
              <button className="btn btn-danger-solid" onClick={deleteAll}
                disabled={confirmation !== "APAGAR" || deleting}>
                {deleting ? "Apagando…" : "Apagar tudo para sempre"}
              </button>
            </div>
          </div>
        </div>
      )}
    </>
  );
}
