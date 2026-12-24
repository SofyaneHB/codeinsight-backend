package com.codeinsight.service;

/** Echec d'import GitHub. Exception verifiee : le conteneur EJB ne l'enveloppe pas dans une EJBException. */
public class GitHubImportException extends Exception {

    public enum Code {
        URL_INVALIDE(400),
        REFERENCE_INVALIDE(400),
        PROJET_INVALIDE(400),
        DEPOT_INACCESSIBLE(404),
        REFERENCE_INTROUVABLE(404),
        DEPOT_TROP_VOLUMINEUX(413),
        GIT_INDISPONIBLE(500),
        AUTHENTIFICATION_REFUSEE(502),
        CLONAGE_ECHOUE(502),
        DELAI_DEPASSE(504);

        private final int statutHttp;

        Code(int statutHttp) {
            this.statutHttp = statutHttp;
        }

        public int statutHttp() {
            return statutHttp;
        }
    }

    private final Code code;

    public GitHubImportException(Code code, String message) {
        super(message);
        this.code = code;
    }

    public Code getCode() {
        return code;
    }
}
