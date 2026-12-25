package com.codeinsight.service;

import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import com.codeinsight.service.GitHubImportException.Code;
import com.codeinsight.util.AppConfig;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Clone un depot GitHub dans un espace temporaire, avec duree, taille et nombre de fichiers limites. */
@Stateless
@TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
public class GitHubRepositoryService {

    private static final Logger LOGGER = Logger.getLogger(GitHubRepositoryService.class.getName());
    private static final String BASE = "https://github.com/";
    private static final Pattern URL_DEPOT = Pattern.compile(
            "(?i:https://(?:www\\.)?github\\.com)/([A-Za-z0-9][A-Za-z0-9_-]{0,38})/([A-Za-z0-9._-]{1,100}?)(?:\\.git)?/?");
    private static final Pattern REFERENCE = Pattern.compile("[A-Za-z0-9_][A-Za-z0-9._/+@#-]*");
    /** Longueur de la colonne Projet.cheminStockage, ou la source est enregistree. */
    private static final int LONGUEUR_MAX_SOURCE = 255;

    /** Espace temporaire contenant un clone ; sa fermeture supprime tous les fichiers. */
    public record DepotClone(Path espace) implements AutoCloseable {
        public Path racine() {
            return espace.resolve("depot");
        }

        @Override
        public void close() {
            supprimer(espace);
        }
    }

    private final String protocole;

    public GitHubRepositoryService() {
        this("https");
    }

    GitHubRepositoryService(String protocole) {
        this.protocole = protocole;
    }

    /** Valide l'URL et la reference, puis retourne la source canonique "https://github.com/o/r.git[#reference]". */
    public static String validerSource(String url, String reference) throws GitHubImportException {
        Matcher m = URL_DEPOT.matcher(url == null ? "" : url.trim());
        if (!m.matches() || m.group(2).equals(".") || m.group(2).equals("..")) {
            throw new GitHubImportException(Code.URL_INVALIDE,
                    "URL GitHub invalide. Format attendu : https://github.com/proprietaire/depot");
        }
        String source = BASE + m.group(1) + "/" + m.group(2) + ".git";
        if (reference != null && !reference.isBlank()) {
            String ref = reference.trim();
            if (!REFERENCE.matcher(ref).matches() || ref.contains("..")) {
                throw new GitHubImportException(Code.REFERENCE_INVALIDE, "Nom de branche ou de tag invalide.");
            }
            source += "#" + ref;
        }
        if (source.length() > LONGUEUR_MAX_SOURCE) {
            throw new GitHubImportException(Code.REFERENCE_INVALIDE, "Nom de branche ou de tag trop long.");
        }
        return source;
    }

    public static boolean estSourceGitHub(String source) {
        return source != null && source.startsWith(BASE);
    }

    /** Retourne "proprietaire/depot" pour une source canonique. */
    public static String nomDepot(String source) {
        Matcher m = URL_DEPOT.matcher(source.split("#", 2)[0]);
        return m.matches() ? m.group(1) + "/" + m.group(2) : source;
    }

    /** Liste les fichiers du depot sans telecharger leur contenu. */
    public List<String> listerFichiers(String source) throws IOException, GitHubImportException {
        try (DepotClone clone = creerEspace()) {
            executerGit(clone.espace(), commandeClone(source, "--filter=blob:none", "--no-checkout"));
            String sortie;
            try {
                sortie = executerGit(clone.espace(),
                        List.of("-C", "depot", "ls-tree", "-r", "-z", "--name-only", "HEAD"));
            } catch (GitHubImportException e) {
                if (e.getCode() != Code.CLONAGE_ECHOUE) throw e;
                throw new GitHubImportException(Code.PROJET_INVALIDE, "Le depot GitHub est vide.");
            }
            List<String> fichiers = List.of(sortie.split("\0"));
            if (fichiers.size() > AppConfig.githubMaxFiles()) throw tropVolumineux();
            return fichiers;
        }
    }

    /** Clone la source ; l'appelant doit fermer le resultat. En cas d'echec, rien ne reste sur le disque. */
    public DepotClone cloner(String source) throws IOException, GitHubImportException {
        DepotClone clone = creerEspace();
        boolean reussi = false;
        try {
            executerGit(clone.espace(), commandeClone(source));
            reussi = true;
            return clone;
        } finally {
            if (!reussi) clone.close();
        }
    }

    private static DepotClone creerEspace() throws IOException {
        Path base = Path.of(AppConfig.githubTempDir());
        Files.createDirectories(base);
        return new DepotClone(Files.createTempDirectory(base, "depot-").toRealPath());
    }

    private static List<String> commandeClone(String source, String... options) {
        int separateur = source.indexOf('#');
        List<String> commande = new ArrayList<>(List.of("clone", "--depth=1", "--no-tags", "--template="));
        commande.addAll(List.of(options));
        if (separateur >= 0) commande.add("--branch=" + source.substring(separateur + 1));
        commande.addAll(List.of("--", separateur < 0 ? source : source.substring(0, separateur), "depot"));
        return commande;
    }

    private String executerGit(Path espace, List<String> arguments) throws IOException, GitHubImportException {
        // Aucun identifiant local, aucun autre protocole, et aucun lien symbolique vers l'exterieur du clone.
        List<String> commande = new ArrayList<>(List.of("git", "-c", "credential.helper=",
                "-c", "protocol.allow=never", "-c", "protocol." + protocole + ".allow=always",
                "-c", "core.symlinks=false"));
        commande.addAll(arguments);
        Path journal = espace.resolve("git.log");
        ProcessBuilder pb = new ProcessBuilder(commande).directory(espace.toFile())
                .redirectErrorStream(true).redirectOutput(journal.toFile());
        configurerEnvironnement(pb.environment());

        long echeance = System.nanoTime() + TimeUnit.SECONDS.toNanos(AppConfig.githubCloneTimeoutSeconds());
        Process process;
        try {
            process = pb.start();
        } catch (IOException e) {
            LOGGER.log(Level.SEVERE, "Impossible de lancer git", e);
            throw new GitHubImportException(Code.GIT_INDISPONIBLE, "Git n'est pas disponible sur le serveur.");
        }
        try {
            process.getOutputStream().close();
            while (!process.waitFor(250, TimeUnit.MILLISECONDS)) {
                if (System.nanoTime() - echeance > 0) {
                    throw new GitHubImportException(Code.DELAI_DEPASSE,
                            "Le clonage du depot GitHub a depasse le delai autorise.");
                }
                verifierLimites(espace);
            }
            verifierLimites(espace);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new GitHubImportException(Code.CLONAGE_ECHOUE, "Le clonage du depot GitHub a ete interrompu.");
        } finally {
            arreter(process);
        }
        String sortie = new String(Files.readAllBytes(journal), StandardCharsets.UTF_8);
        if (process.exitValue() != 0) throw traduireErreur(sortie);
        return sortie;
    }

    private static void configurerEnvironnement(Map<String, String> env) {
        env.put("LC_ALL", "C"); // traduireErreur() lit les messages anglais de git
        env.put("LANGUAGE", "");
        env.put("GIT_TERMINAL_PROMPT", "0");
        env.put("GIT_ASKPASS", "");
        env.put("GIT_LFS_SKIP_SMUDGE", "1");
        String jeton = AppConfig.githubCloneToken();
        if (jeton == null || jeton.isBlank()) return;
        // Par l'environnement : le jeton n'apparait ni dans la liste des processus ni dans .git/config.
        String identifiants = Base64.getEncoder().encodeToString(
                ("x-access-token:" + jeton.trim()).getBytes(StandardCharsets.UTF_8));
        int index = Integer.parseInt(env.getOrDefault("GIT_CONFIG_COUNT", "0"));
        env.put("GIT_CONFIG_KEY_" + index, "http." + BASE + ".extraHeader");
        env.put("GIT_CONFIG_VALUE_" + index, "Authorization: Basic " + identifiants);
        env.put("GIT_CONFIG_COUNT", String.valueOf(index + 1));
    }

    private static void verifierLimites(Path espace) throws IOException, GitHubImportException {
        long[] totaux = new long[2];
        Files.walkFileTree(espace, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path fichier, BasicFileAttributes attributs) {
                totaux[0]++;
                totaux[1] += attributs.size();
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFileFailed(Path fichier, IOException e) {
                return FileVisitResult.CONTINUE; // git deplace des fichiers pendant le parcours
            }

            @Override
            public FileVisitResult postVisitDirectory(Path dossier, IOException e) {
                return FileVisitResult.CONTINUE;
            }
        });
        if (totaux[0] > AppConfig.githubMaxFiles() || totaux[1] > AppConfig.githubMaxSizeBytes()) {
            throw tropVolumineux();
        }
    }

    private static GitHubImportException tropVolumineux() {
        return new GitHubImportException(Code.DEPOT_TROP_VOLUMINEUX,
                "Le depot GitHub depasse la taille ou le nombre de fichiers autorise.");
    }

    private static GitHubImportException traduireErreur(String sortie) {
        LOGGER.log(Level.WARNING, "Echec de git : {0}", sortie.substring(0, Math.min(sortie.length(), 2000)));
        if (sortie.contains("not found in upstream")) {
            return new GitHubImportException(Code.REFERENCE_INTROUVABLE,
                    "Branche ou tag introuvable dans le depot GitHub.");
        }
        boolean refuse = sortie.contains("could not read Username") || sortie.contains("Authentication failed");
        String jeton = AppConfig.githubCloneToken();
        if (refuse && jeton != null && !jeton.isBlank()) {
            return new GitHubImportException(Code.AUTHENTIFICATION_REFUSEE,
                    "GitHub a refuse le jeton configure sur le serveur (GITHUB_CLONE_TOKEN).");
        }
        if (refuse || sortie.contains("error: 403") || sortie.contains("epository not found")
                || (sortie.contains("fatal: repository") && sortie.contains("not found"))) {
            return new GitHubImportException(Code.DEPOT_INACCESSIBLE,
                    "Depot GitHub introuvable ou prive. Verifiez l'URL et les droits d'acces du serveur.");
        }
        return new GitHubImportException(Code.CLONAGE_ECHOUE,
                "Le clonage du depot GitHub a echoue. Verifiez la connexion du serveur a GitHub et reessayez.");
    }

    private static void arreter(Process process) {
        if (!process.isAlive()) return;
        List<ProcessHandle> arbre = Stream.concat(process.descendants(), Stream.of(process.toHandle())).toList();
        arbre.forEach(ProcessHandle::destroyForcibly);
        arbre.forEach(p -> p.onExit().completeOnTimeout(p, 5, TimeUnit.SECONDS).join());
    }

    private static void supprimer(Path espace) {
        try (Stream<Path> chemins = Files.walk(espace)) {
            for (Path chemin : chemins.sorted(Comparator.reverseOrder()).toList()) {
                // Sous Windows, les objets git sont en lecture seule : File.delete() echoue sans setWritable().
                if (!chemin.toFile().delete() && chemin.toFile().setWritable(true)) chemin.toFile().delete();
            }
        } catch (IOException | UncheckedIOException e) {
            LOGGER.log(Level.WARNING, "Erreur pendant la suppression de " + espace, e);
        }
        if (Files.exists(espace)) LOGGER.log(Level.WARNING, "Espace temporaire non supprime : {0}", espace);
    }
}
