"use client";
import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { api, errorMessage } from "@/lib/api";

export default function RegisterPage() {
  const router = useRouter();
  const [name, setName] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);

  async function submit(e: React.FormEvent) {
    e.preventDefault(); setError(""); setLoading(true);
    try {
      const res = await api.register(name.trim(), email.trim(), password);
      router.replace(`/verificar-email?email=${encodeURIComponent(res.email)}`);
    } catch (err) { setError(errorMessage(err)); setLoading(false); }
  }
  return (
    <div className="form-card">
      <h1>Criar conta</h1>
      <p className="muted">A gente manda um código de 6 dígitos pro seu e-mail pra confirmar que ele é seu mesmo.</p>
      {error && <div className="alert" role="alert">{error}</div>}
      <form onSubmit={submit}>
        <div className="field"><label htmlFor="name">Nome</label>
          <input id="name" className="input" required autoComplete="name" value={name} onChange={(e) => setName(e.target.value)} placeholder="Seu nome" /></div>
        <div className="field"><label htmlFor="email">E-mail</label>
          <input id="email" className="input" type="email" required autoComplete="email" value={email} onChange={(e) => setEmail(e.target.value)} placeholder="voce@email.com" /></div>
        <div className="field"><label htmlFor="password">Senha</label>
          <input id="password" className="input" type="password" required autoComplete="new-password" value={password} onChange={(e) => setPassword(e.target.value)} placeholder="Crie uma senha" /></div>
        <button className="btn btn-primary" style={{ width: "100%" }} disabled={loading}>{loading ? "Criando conta…" : "Criar conta"}</button>
      </form>
      <p className="muted small" style={{ textAlign: "center", marginTop: 18 }}>
        Já tem conta? <Link href="/login" style={{ color: "var(--accent2)", fontWeight: 700 }}>Entrar</Link>
      </p>
    </div>
  );
}
