package com.codeinsight.service;

import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import com.codeinsight.dao.ProjetDao;
import com.codeinsight.model.Projet;
import com.codeinsight.model.Utilisateur;
import com.codeinsight.util.AppConfig;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.*;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

@Stateless
public class ProjetService {

    @Inject
    private ProjetDao projetDao;

    public List<Projet> projetsDe(Utilisateur u) {
        return projetDao.findByUtilisateur(u.getId());
    }

    /** Importe un zip, verifie la structure Java/Jakarta EE puis enregistre le projet. */
    public Projet importer(Utilisateur proprietaire, String nom, InputStream zip) throws IOException {
        if (nom == null || nom.isBlank()) {
            throw new IllegalArgumentException("Le nom du projet est obligatoire.");
        }
        Path base = Path.of(AppConfig.uploadDir());
        Files.createDirectories(base);
        Path cible = Files.createTempDirectory(base, "projet-");
        extraire(zip, cible);
        if (!estProjetJavaValide(cible)) {
            supprimerRecursivement(cible);
            throw new IllegalArgumentException("Le fichier n'est pas un projet Java/Jakarta EE valide.");
        }
        Projet p = new Projet();
        p.setNom(nom);
        p.setUtilisateur(proprietaire);
        p.setCheminStockage(cible.toString());
        return projetDao.save(p);
    }

    public Projet trouverPourUtilisateur(Long id, Utilisateur utilisateur) {
        return projetDao.findById(id)
                .filter(p -> p.getUtilisateur().getId().equals(utilisateur.getId()))
                .orElseThrow(() -> new SecurityException("Projet inaccessible."));
    }

    private void supprimerRecursivement(Path racine) {
        try (var paths = Files.walk(racine)) {
            paths.sorted((a, b) -> b.compareTo(a)).forEach(p -> {
                try { Files.deleteIfExists(p); } catch (IOException ignored) { }
            });
        } catch (IOException ignored) { }
    }

    /** Regle metier : seul un projet Java/Jakarta EE est accepte (pom.xml / build.gradle + sources .java). */
    boolean estProjetJavaValide(Path racine) throws IOException {
        try (var s = Files.walk(racine)) {
            boolean aBuild = false, aJava = false;
            for (Path p : (Iterable<Path>) s::iterator) {
                String n = p.getFileName().toString();
                if (n.equals("pom.xml") || n.startsWith("build.gradle")) aBuild = true;
                if (n.endsWith(".java")) aJava = true;
            }
            return aBuild && aJava;
        }
    }

    private void extraire(InputStream in, Path dest) throws IOException {
        try (ZipInputStream zis = new ZipInputStream(in)) {
            ZipEntry e;
            while ((e = zis.getNextEntry()) != null) {
                Path out = dest.resolve(e.getName()).normalize();
                if (!out.startsWith(dest)) throw new IOException("Entree zip invalide : " + e.getName()); // zip-slip
                if (e.isDirectory()) Files.createDirectories(out);
                else { Files.createDirectories(out.getParent()); Files.copy(zis, out, StandardCopyOption.REPLACE_EXISTING); }
            }
        }
    }
}
