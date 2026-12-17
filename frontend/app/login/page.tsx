"use client";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { api, errorMessage, setToken } from "@/lib/api";

export default function LoginPage() {
  const router = useRouter();
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  async function submit(e: React.FormEvent) {
    e.preventDefault(); setError(""); setLoading(true);
    try {
      const res = await api.login(email.trim(), password);
      setToken(res.token); router.replace("/");
    } catch (err) {
      const message = errorMessage(err);
      if (message.includes("Confirme seu e-mail")) {
        await api.resendCode(email.trim()).catch(() => undefined);
        router.replace(`/verificar-email?email=${encodeURIComponent(email.trim())}`);
        return;
      }
      setError(message); setLoading(false);
    }
  }
  return (
    <div className="form-card">
      <h1>Entrar</h1>
      <p className="muted">Que bom te ver de novo. Continue de onde parou.</p>
      {error && <div className="alert" role="alert">{error}</div>}
      <form onSubmit={submit}>
        <div className="field"><label htmlFor="email">E-mail</label>
          <input id="email" className="input" type="email" required autoComplete="email" value={email} onChange={(e) => setEmail(e.target.value)} placeholder="voce@email.com" /></div>
        <div className="field"><label htmlFor="password">Senha</label>
          <input id="password" className="input" type="password" required autoComplete="current-password" value={password} onChange={(e) => setPassword(e.target.value)} placeholder="Sua senha" /></div>
        <button className="btn btn-primary" style={{ width: "100%" }} disabled={loading}>{loading ? "Entrando…" : "Entrar"}</button>
      </form>
      <p className="muted small" style={{ textAlign: "center", marginTop: 18 }}>
        Ainda não tem conta? <Link href="/register" style={{ color: "var(--accent2)", fontWeight: 700 }}>Criar conta</Link>
        <br /><Link href="/esqueci-senha" style={{ color: "var(--accent2)", fontWeight: 700 }}>Esqueci minha senha</Link>
      </p>
    </div>
  );
}
