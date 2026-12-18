"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useRef, useState, type DragEvent, type FormEvent } from "react";

import { api } from "@/lib/api";
import type { Projet } from "@/lib/types";

export default function ImportProjectPage() {
  const router = useRouter();

  const [fileName, setFileName] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [dragging, setDragging] = useState(false);

  const fileInput = useRef<HTMLInputElement>(null);

  function acceptFile(file?: File) {
    if (!file) return;

    if (!file.name.toLowerCase().endsWith(".zip")) {
      setError("Le fichier doit être une archive .zip.");
      setFileName("");

      if (fileInput.current) fileInput.current.value = "";
      return;
    }
    setError("");
    setFileName(file.name);
  }

  function handleDrop(event: DragEvent<HTMLLabelElement>) {
    event.preventDefault();
    setDragging(false);

    const file = event.dataTransfer.files[0];

    if (!file) return;
    acceptFile(file);

    if (file.name.toLowerCase().endsWith(".zip") && fileInput.current) {
      const transfer = new DataTransfer();
      transfer.items.add(file);
      fileInput.current.files = transfer.files;
    }
  }

  async function submit(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();

    setError("");
    setBusy(true);

    try {
      const form = new FormData(event.currentTarget);

      const project = await api.post<Projet>("/projets", form);

      router.push("/projets");
      router.refresh();
      void project;

    } catch (reason) {
      setError(reason instanceof Error ? reason.message : "L’import a échoué");

    } finally { 
      setBusy(false); 
    }
  }

  return <div className="content-wrap import-page">

    <Link className="back-link" href="/projets">← Tous les projets</Link>

    <header className="page-heading compact-heading"><div><span className="eyebrow">AJOUTER UN DÉPÔT</span><h1>Importer un projet</h1><p>Choisissez une archive ZIP et donnez-lui un nom identifiable</p></div></header>

    <div className="import-layout">
      
      <section className="panel import-panel" aria-labelledby="import-title">
        <div className="panel-heading"><div><h2 id="import-title">Détails du dépôt</h2><p>Les fichiers seront associés à votre compte.</p></div></div>

        <form onSubmit={submit} className="form-stack import-form">
          <label htmlFor="project-name">Nom du projet<input id="project-name" name="nom" placeholder="Ex. Portail client" required maxLength={120} disabled={busy} /></label>
          <div className="field-group"><span className="field-label" id="archive-label">Archive ZIP</span><label className={`dropzone${dragging ? " is-dragging" : ""}`} htmlFor="archive" aria-describedby="archive-help" onDragOver={(event) => { event.preventDefault(); setDragging(true); }} onDragLeave={() => setDragging(false)} onDrop={handleDrop}>
            <strong aria-live="polite">{fileName || "Déposez une archive ZIP"}</strong><span>{fileName ? "Fichier sélectionné" : "Glissez votre fichier ici ou parcourez vos dossiers."}</span><small id="archive-help">ZIP uniquement · sources Java et fichier pom.xml</small><input ref={fileInput} id="archive" name="archive" type="file" accept=".zip,application/zip" aria-labelledby="archive-label" required disabled={busy} onChange={(event) => acceptFile(event.target.files?.[0])} />
          </label></div>
          {error && <div className="alert alert-error" role="alert">{error}</div>}
          {busy && <div className="upload-progress" role="status" aria-live="polite"><span className="upload-progress-track"><i /></span><span>Envoi de l’archive au serveur…</span></div>}
          <div className="form-actions"><Link className="button button-quiet" href="/projets">Annuler</Link><button className="button button-primary" disabled={busy} aria-live="polite">{busy ? "Import en cours…" : "Importer le projet"}</button></div>
        </form>

      </section>
      <aside className="import-aside"><h2>Avant l’import</h2><p>Le service analyse les projets Java structurés avec Maven. Vérifiez que l’archive contient les sources et le fichier de configuration du projet.</p><ul><li>Archive au format ZIP</li><li>Sources Java incluses</li><li>Fichier <code>pom.xml</code> à la racine du projet</li></ul></aside>
    </div>
  </div>;
}
