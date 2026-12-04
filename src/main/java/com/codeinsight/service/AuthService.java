package com.codeinsight.service;

import jakarta.ejb.Stateless;
import jakarta.inject.Inject;
import com.codeinsight.dao.UtilisateurDao;
import com.codeinsight.model.Utilisateur;
import com.codeinsight.model.enums.Role;
import com.codeinsight.util.PasswordUtil;
import java.util.Locale;
import java.util.Optional;

@Stateless
public class AuthService {

    @Inject
    private UtilisateurDao utilisateurDao;

    public Optional<Utilisateur> authentifier(String email, String motDePasse) {
        if (email == null || email.isBlank() || motDePasse == null || motDePasse.isEmpty()) {
            return Optional.empty();
        }
        return utilisateurDao.findByEmail(normaliserEmail(email))
                .filter(u -> PasswordUtil.verify(motDePasse, u.getMotDePasseHash()));
    }

    public Utilisateur inscrire(String nom, String email, String motDePasse) {
        String nomValide = nom == null ? "" : nom.trim();
        String emailValide = normaliserEmail(email);
        if (nomValide.isBlank()) {
            throw new IllegalArgumentException("Le nom est obligatoire.");
        }
        if (emailValide.length() > 254 || !emailValide.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            throw new IllegalArgumentException("Saisissez une adresse e-mail valide.");
        }
        if (motDePasse == null || motDePasse.length() < 8 || motDePasse.length() > 72) {
            throw new IllegalArgumentException("Le mot de passe doit contenir entre 8 et 72 caracteres.");
        }
        if (utilisateurDao.findByEmail(emailValide).isPresent()) {
            throw new IllegalArgumentException("Cette adresse e-mail est deja utilisee.");
        }
        Utilisateur u = new Utilisateur();
        u.setNom(nomValide);
        u.setEmail(emailValide);
        u.setMotDePasseHash(PasswordUtil.hash(motDePasse));
        u.setRole(Role.DEVELOPPEUR);
        return utilisateurDao.save(u);
    }

    private String normaliserEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }
}
