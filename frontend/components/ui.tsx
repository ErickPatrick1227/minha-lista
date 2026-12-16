"use client";
import { useState } from "react";

export function Poster({ src, name, className = "poster" }: { src: string | null; name: string; className?: string }) {
  const [failed, setFailed] = useState(false);
  if (!src || failed) return <div className={`${className} poster-fallback`} aria-label={name}><span>{name.slice(0, 1).toUpperCase()}</span></div>;
  // img simples de propósito: capa com fallback fácil, sem otimização do next/image
  // eslint-disable-next-line @next/next/no-img-element
  return <img className={className} src={src} alt={`Capa de ${name}`} loading="lazy" onError={() => setFailed(true)} />;
}

export function Loading({ text = "Carregando…" }: { text?: string }) {
  return <div className="state" role="status"><div className="spinner" aria-hidden="true" /><p>{text}</p></div>;
}
export function ErrorState({ message, onRetry }: { message: string; onRetry?: () => void }) {
  return <div className="state" role="alert"><p className="state-title">Ops!</p><p>{message}</p>
    {onRetry && <button className="btn btn-ghost" onClick={onRetry}>Tentar de novo</button>}</div>;
}
export function EmptyState({ title, text, action }: { title: string; text: string; action?: React.ReactNode }) {
  return <div className="state"><p className="state-title">{title}</p><p>{text}</p>{action}</div>;
}

export function Stars({ value, onChange, disabled }: { value: number | null; onChange?: (v: number) => void; disabled?: boolean }) {
  return (
    <div className="stars" role={onChange ? "radiogroup" : undefined} aria-label={value ? `Sua nota: ${value} de 5` : "Sem nota"}>
      {[1, 2, 3, 4, 5].map((n) => (
        <button key={n} type="button" disabled={!onChange || disabled}
          className={`star ${value && n <= value ? "star-on" : ""}`}
          aria-label={`${n} ${n === 1 ? "estrela" : "estrelas"}`}
          onClick={() => onChange?.(value === n ? 0 : n)}>★</button>
      ))}
    </div>
  );
}

export function ProgressBar({ percent }: { percent: number }) {
  const p = Math.max(0, Math.min(100, Math.round(percent || 0)));
  return <div className="progress" role="progressbar" aria-valuenow={p} aria-valuemin={0} aria-valuemax={100}>
    <div className="progress-fill" style={{ width: `${p}%` }} /></div>;
}
