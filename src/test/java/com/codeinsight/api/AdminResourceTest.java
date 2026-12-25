package com.codeinsight.api;

import com.codeinsight.dao.UtilisateurDao;
import com.codeinsight.model.Utilisateur;
import com.codeinsight.model.enums.Role;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.ws.rs.core.Response;
import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AdminResourceTest {
    @Test
    void promotesUserAndReturnsUpdatedUser() throws Exception {
        Utilisateur developer = user(7L, Role.DEVELOPPEUR);
        InMemoryUtilisateurDao dao = new InMemoryUtilisateurDao(Map.of(7L, developer));
        AdminResource resource = resource(dao);

        Response response = resource.promouvoir(7L, requestWith(user(1L, Role.ADMINISTRATEUR)));

        assertEquals(200, response.getStatus());
        assertEquals(Role.ADMINISTRATEUR, developer.getRole());
        assertEquals(Role.ADMINISTRATEUR, ((Map<?, ?>) response.getEntity()).get("role"));
        assertEquals(developer, dao.saved);
    }

    @Test
    void requiresAdministratorToPromoteUsers() throws Exception {
        AdminResource resource = resource(new InMemoryUtilisateurDao(Map.of()));

        assertEquals(401, resource.promouvoir(7L, requestWith(null)).getStatus());
        assertEquals(403, resource.promouvoir(7L, requestWith(user(2L, Role.DEVELOPPEUR))).getStatus());
    }

    @Test
    void returnsNotFoundForUnknownUser() throws Exception {
        AdminResource resource = resource(new InMemoryUtilisateurDao(Map.of()));

        assertEquals(404, resource.promouvoir(999L, requestWith(user(1L, Role.ADMINISTRATEUR))).getStatus());
    }

    private static Utilisateur user(long id, Role role) {
        Utilisateur user = new Utilisateur();
        user.setId(id);
        user.setNom("User " + id);
        user.setEmail("user" + id + "@example.com");
        user.setRole(role);
        return user;
    }

    private static AdminResource resource(UtilisateurDao dao) throws Exception {
        AdminResource resource = new AdminResource();
        Field field = AdminResource.class.getDeclaredField("utilisateurDao");
        field.setAccessible(true);
        field.set(resource, dao);
        return resource;
    }

    private static HttpServletRequest requestWith(Utilisateur user) {
        HttpSession session = (HttpSession) Proxy.newProxyInstance(
                HttpSession.class.getClassLoader(),
                new Class<?>[] {HttpSession.class},
                (proxy, method, args) -> method.getName().equals("getAttribute") ? user : null);
        return (HttpServletRequest) Proxy.newProxyInstance(
                HttpServletRequest.class.getClassLoader(),
                new Class<?>[] {HttpServletRequest.class},
                (proxy, method, args) -> method.getName().equals("getSession") ? session : null);
    }

    private static final class InMemoryUtilisateurDao extends UtilisateurDao {
        private final Map<Long, Utilisateur> users;
        private Utilisateur saved;

        private InMemoryUtilisateurDao(Map<Long, Utilisateur> users) {
            this.users = new HashMap<>(users);
        }

        @Override
        public Optional<Utilisateur> findById(Long id) {
            return Optional.ofNullable(users.get(id));
        }

        @Override
        public Utilisateur save(Utilisateur user) {
            saved = user;
            users.put(user.getId(), user);
            return user;
        }
    }
}
