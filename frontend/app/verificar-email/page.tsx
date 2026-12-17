"use client";
import Link from "next/link";
import { useRouter, useSearchParams } from "next/navigation";
import { Suspense, useState } from "react";
import { api, errorMessage, setToken } from "@/lib/api";

function VerifyForm() {
  const router = useRouter();
  const params = useSearchParams();
  const [email, setEmail] = useState(params.get("email") || "");
  const [code, setCode] = useState("");
  const [error, setError] = useState("");
  const [info, setInfo] = useState("");
  const [loading, setLoading] = useState(false);

  async function submit(e: React.FormEvent) {
    e.preventDefault(); setError(""); setLoading(true);
    try {
      const res = await api.verifyEmail(email.trim(), code.trim());
      setToken(res.token); router.replace("/");
    } catch (err) { setError(errorMessage(err)); setLoading(false); }
  }

  async function resend() {
    setError(""); setInfo("");
    try {
      const res = await api.resendCode(email.trim());
      setInfo(res.message);
    } catch (err) { setError(errorMessage(err)); }
  }

  return (
    <div className="form-card">
      <h1>Confirme seu e-mail</h1>
      <p className="muted">Mandamos um código de 6 dígitos para o seu e-mail. Ele vale por 15 minutos. Confere também a caixa de spam.</p>
      {error && <div className="alert" role="alert">{error}</div>}
      {info && <div className="alert" role="status">{info}</div>}
      <form onSubmit={submit}>
        <div className="field"><label htmlFor="email">E-mail</label>
          <input id="email" className="input" type="email" required autoComplete="email" value={email} onChange={(e) => setEmail(e.target.value)} placeholder="voce@email.com" /></div>
        <div className="field"><label htmlFor="code">Código</label>
          <input id="code" className="input" required inputMode="numeric" autoComplete="one-time-code" maxLength={6} value={code} onChange={(e) => setCode(e.target.value.replace(/\D/g, ""))} placeholder="123456" style={{ fontSize: 24, letterSpacing: 8, textAlign: "center" }} /></div>
        <button className="btn btn-primary" style={{ width: "100%" }} disabled={loading}>{loading ? "Confirmando…" : "Confirmar e entrar"}</button>
      </form>
      <p className="muted small" style={{ textAlign: "center", marginTop: 18 }}>
        Não chegou? <button type="button" onClick={resend} style={{ color: "var(--accent2)", fontWeight: 700, background: "none", border: "none", cursor: "pointer" }}>Reenviar código</button>
        <br />Errou o e-mail? <Link href="/register" style={{ color: "var(--accent2)", fontWeight: 700 }}>Cadastrar de novo</Link>
      </p>
    </div>
  );
}

export default function VerifyEmailPage() {
  return <Suspense><VerifyForm /></Suspense>;
}
