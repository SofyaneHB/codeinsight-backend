package com.codeinsight.service;

import jakarta.ejb.Stateless;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import com.codeinsight.model.ProblemeDetecte;
import com.codeinsight.model.enums.Gravite;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import javax.xml.parsers.DocumentBuilderFactory;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import java.nio.file.Files;

/** Lance PMD et SpotBugs sur un projet et convertit leurs resultats en ProblemeDetecte. */
@Stateless
@TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
public class StaticAnalysisService {

    @FunctionalInterface
    interface CommandRunner {
        int executer(Path racine, String... commande) throws Exception;
    }

    private final CommandRunner commandRunner;

    public StaticAnalysisService() {
        this(StaticAnalysisService::executerProcessus);
    }

    StaticAnalysisService(CommandRunner commandRunner) {
        this.commandRunner = commandRunner;
    }

    public List<ProblemeDetecte> analyser(Path racineProjet) throws Exception {
        if (!Files.isDirectory(racineProjet)) {
            throw new IllegalArgumentException(
                    "Les sources importees ne sont plus disponibles sur le serveur. Reimportez le projet avant l'analyse.");
        }
        Path racineMaven = trouverRacineMaven(racineProjet);
        List<ProblemeDetecte> resultats = new ArrayList<>();
        resultats.addAll(lancerPmd(racineMaven));
        resultats.addAll(lancerSpotBugs(racineMaven));
        return resultats;
    }

    private Path trouverRacineMaven(Path racineProjet) throws java.io.IOException {
        List<Path> poms;
        try (var chemins = Files.walk(racineProjet)) {
            poms = chemins.filter(Files::isRegularFile)
                    .filter(path -> path.getFileName().toString().equals("pom.xml"))
                    .filter(path -> !contientRepertoireIgnore(racineProjet.relativize(path)))
                    .sorted(Comparator.comparingInt(path ->
                            racineProjet.relativize(path.getParent()).getNameCount()))
                    .toList();
        }
        if (poms.isEmpty()) {
            throw new IllegalArgumentException(
                    "Aucun pom.xml Maven trouve dans le projet importe; l'analyse Gradle n'est pas prise en charge.");
        }
        int profondeurMinimale = racineProjet.relativize(poms.get(0).getParent()).getNameCount();
        long racinesAuMemeNiveau = poms.stream()
                .filter(path -> racineProjet.relativize(path.getParent()).getNameCount() == profondeurMinimale)
                .count();
        if (racinesAuMemeNiveau > 1) {
            throw new IllegalArgumentException(
                    "Plusieurs projets Maven candidats ont ete trouves au meme niveau dans l'archive.");
        }
        return poms.get(0).getParent();
    }

    private boolean contientRepertoireIgnore(Path cheminRelatif) {
        for (Path partie : cheminRelatif) {
            String nom = partie.toString();
            if (nom.equals("target") || nom.equals(".git") || nom.equals(".idea")) return true;
        }
        return false;
    }

    private List<ProblemeDetecte> lancerPmd(Path racine) throws Exception {
        int exit = commandRunner.executer(racine,
                "mvn", "-q", "org.apache.maven.plugins:maven-pmd-plugin:3.28.0:pmd",
                "-Dpmd.outputFormat=xml");
        verifierSucces(exit, "PMD");
        Path rapport = racine.resolve("target/pmd.xml");
        if (!Files.isRegularFile(rapport)) {
            throw new IllegalStateException("PMD n'a pas genere son rapport.");
        }
        Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(rapport.toFile());
        NodeList violations = doc.getElementsByTagName("violation");
        List<ProblemeDetecte> resultats = new ArrayList<>();
        for (int i = 0; i < violations.getLength(); i++) {
            Element v = (Element) violations.item(i);
            ProblemeDetecte p = new ProblemeDetecte();
            p.setCategorie("PMD");
            p.setFichier(normaliserChemin(racine, v.getParentNode().getAttributes()
                    .getNamedItem("name").getNodeValue()));
            p.setLigne(parseEntier(v.getAttribute("beginline")));
            p.setMessage(v.getTextContent().trim());
            p.setGravite(gravitePmd(parseEntier(v.getAttribute("priority"))));
            resultats.add(p);
        }
        return resultats;
    }

    static Gravite gravitePmd(int priorite) {
        return switch (priorite) {
            case 1, 2 -> Gravite.HAUTE;
            case 3, 4 -> Gravite.MOYENNE;
            default -> Gravite.FAIBLE;
        };
    }

    private int parseEntier(String valeur) {
        try { return Integer.parseInt(valeur); } catch (NumberFormatException e) { return 0; }
    }

    private String normaliserChemin(Path racine, String chemin) {
        try { return racine.toAbsolutePath().normalize().relativize(Path.of(chemin).toAbsolutePath().normalize()).toString(); }
        catch (Exception e) { return chemin; }
    }

    private static int executerProcessus(Path racine, String... commande) throws IOException, InterruptedException {
        ProcessBuilder pb = new ProcessBuilder(commande);
        pb.directory(racine.toFile());
        pb.redirectErrorStream(true);
        Process process = pb.start();
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        try (InputStream stream = process.getInputStream()) {
            byte[] buffer = new byte[2048];
            int read;
            while ((read = stream.read(buffer)) != -1) {
                int remaining = 8192 - output.size();
                if (remaining > 0) output.write(buffer, 0, Math.min(read, remaining));
            }
        }
        try {
            int exitCode = process.waitFor();
            if (exitCode != 0) {
                throw new IllegalStateException("La commande " + String.join(" ", commande)
                        + " a echoue avec le code de sortie " + exitCode + " : "
                        + output.toString(StandardCharsets.UTF_8));
            }
            return exitCode;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw e;
        }
    }

    private void verifierSucces(int exitCode, String outil) {
        if (exitCode != 0) {
            throw new IllegalStateException(outil + " a echoue avec le code de sortie " + exitCode + ".");
        }
    }

    private List<ProblemeDetecte> lancerSpotBugs(Path racine) throws Exception {
        int compileExit = commandRunner.executer(racine, "mvn", "-q", "-DskipTests", "test-compile");
        verifierSucces(compileExit, "La compilation requise par SpotBugs");
        int exit = commandRunner.executer(racine, "mvn", "-q",
                "com.github.spotbugs:spotbugs-maven-plugin:4.8.6.6:spotbugs",
                "-Dspotbugs.outputFormat=xml",
                "-Dspotbugs.xmlOutput=true");
        verifierSucces(exit, "SpotBugs");
        Path rapport = racine.resolve("target/spotbugsXml.xml");
        if (!Files.isRegularFile(rapport)) {
            throw new IllegalStateException("SpotBugs n'a pas genere son rapport.");
        }
        Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(rapport.toFile());
        NodeList bugs = doc.getElementsByTagName("BugInstance");
        List<ProblemeDetecte> resultats = new ArrayList<>();
        for (int i = 0; i < bugs.getLength(); i++) {
            Element bug = (Element) bugs.item(i);
            ProblemeDetecte p = new ProblemeDetecte();
            p.setCategorie("SpotBugs/" + bug.getAttribute("type"));
            p.setGravite(graviteSpotBugs(parseEntier(bug.getAttribute("priority"))));
            NodeList sources = bug.getElementsByTagName("SourceLine");
            if (sources.getLength() > 0) {
                Element source = (Element) sources.item(0);
                p.setFichier(source.getAttribute("sourcepath"));
                p.setLigne(parseEntier(source.getAttribute("start")));
            }
            NodeList messages = bug.getElementsByTagName("LongMessage");
            p.setMessage(messages.getLength() > 0 ? messages.item(0).getTextContent().trim()
                    : bug.getAttribute("type"));
            resultats.add(p);
        }
        return resultats;
    }

    static Gravite graviteSpotBugs(int rang) {
        return switch (rang) {
            case 1 -> Gravite.HAUTE;
            case 2 -> Gravite.MOYENNE;
            default -> Gravite.FAIBLE;
        };
    }
}
