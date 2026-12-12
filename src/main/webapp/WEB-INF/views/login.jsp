<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="fr">
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<head><meta charset="UTF-8"><title>CodeInsight AI - Connexion</title>
<link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/style.css"></head>
<body>
<h1>Connexion</h1>
<c:if test="${not empty erreur}"><p class="erreur">${erreur}</p></c:if>
<form method="post">
  <input type="email" name="email" placeholder="Email" required>
  <input type="password" name="motDePasse" placeholder="Mot de passe" required>
  <button type="submit">Se connecter</button>
</form>
<p>Pas encore de compte ? <a href="${pageContext.request.contextPath}/register">Creer un compte</a></p>
</body>
</html>
