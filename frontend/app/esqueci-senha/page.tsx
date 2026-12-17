"use client";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { api, errorMessage, setToken } from "@/lib/api";

export default function ForgotPasswordPage() {
  const router = useRouter();
  const [email, setEmail] = useState("");
  const [code, setCode] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [sent, setSent] = useState(false);
  const [error, setError] = useState("");
  const [info, setInfo] = useState("");
  const [loading, setLoading] = useState(false);

  async function sendCode(e: React.FormEvent) {
    e.preventDefault(); setError(""); setLoading(true);
    try {
      const res = await api.forgotPassword(email.trim());
      setInfo(res.message); setSent(true);
    } catch (err) { setError(errorMessage(err)); }
    setLoading(false);
  }

  async function reset(e: React.FormEvent) {
    e.preventDefault(); setError(""); setLoading(true);
    try {
      const res = await api.resetPassword(email.trim(), code.trim(), newPassword);
      setToken(res.token); router.replace("/");
    } catch (err) { setError(errorMessage(err)); setLoading(false); }
  }

  return (
    <div className="form-card">
      <h1>Esqueci minha senha</h1>
      <p className="muted">A gente manda um código de 6 dígitos pro seu e-mail e você cria uma senha nova.</p>
      {error && <div className="alert" role="alert">{error}</div>}
      {info && <div className="alert" role="status">{info}</div>}
      {!sent ? (
        <form onSubmit={sendCode}>
          <div className="field"><label htmlFor="email">E-mail</label>
            <input id="email" className="input" type="email" required autoComplete="email" value={email} onChange={(e) => setEmail(e.target.value)} placeholder="voce@email.com" /></div>
          <button className="btn btn-primary" style={{ width: "100%" }} disabled={loading}>{loading ? "Enviando…" : "Enviar código"}</button>
        </form>
      ) : (
        <form onSubmit={reset}>
          <div className="field"><label htmlFor="code">Código</label>
            <input id="code" className="input" required inputMode="numeric" autoComplete="one-time-code" maxLength={6} value={code} onChange={(e) => setCode(e.target.value.replace(/\D/g, ""))} placeholder="123456" style={{ fontSize: 24, letterSpacing: 8, textAlign: "center" }} /></div>
          <div className="field"><label htmlFor="newPassword">Nova senha</label>
            <input id="newPassword" className="input" type="password" required autoComplete="new-password" value={newPassword} onChange={(e) => setNewPassword(e.target.value)} placeholder="Crie uma senha nova" /></div>
          <button className="btn btn-primary" style={{ width: "100%" }} disabled={loading}>{loading ? "Salvando…" : "Salvar e entrar"}</button>
        </form>
      )}
      <p className="muted small" style={{ textAlign: "center", marginTop: 18 }}>
        Lembrou? <Link href="/login" style={{ color: "var(--accent2)", fontWeight: 700 }}>Entrar</Link>
      </p>
    </div>
  );
}
