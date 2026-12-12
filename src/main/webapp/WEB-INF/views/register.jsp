<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="fr">
<head><meta charset="UTF-8"><title>CodeInsight AI - Creer un compte</title>
<link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/style.css"></head>
<body>
<h1>Creer un compte</h1>
<c:if test="${not empty erreur}"><p class="erreur"><c:out value="${erreur}"/></p></c:if>
<form method="post" action="${pageContext.request.contextPath}/register">
  <label for="nom">Nom</label>
  <input id="nom" type="text" name="nom" value="<c:out value='${nom}'/>" autocomplete="name" required>
  <label for="email">E-mail</label>
  <input id="email" type="email" name="email" value="<c:out value='${email}'/>" autocomplete="email" required>
  <label for="motDePasse">Mot de passe (8 a 72 caracteres)</label>
  <input id="motDePasse" type="password" name="motDePasse" minlength="8" maxlength="72" autocomplete="new-password" required>
  <label for="confirmation">Confirmer le mot de passe</label>
  <input id="confirmation" type="password" name="confirmation" minlength="8" maxlength="72" autocomplete="new-password" required>
  <button type="submit">Creer mon compte</button>
</form>
<p>Deja inscrit ? <a href="${pageContext.request.contextPath}/login">Se connecter</a></p>
</body>
</html>
