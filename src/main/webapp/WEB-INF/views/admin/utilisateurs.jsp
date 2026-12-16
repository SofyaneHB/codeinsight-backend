<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="fr">
<head><meta charset="UTF-8"><title>CodeInsight AI - Gestion des utilisateurs</title>
<link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/style.css"></head>
<body>
<h1>Gestion des utilisateurs</h1>
<p><a href="${pageContext.request.contextPath}/admin">Retour à la supervision</a></p>
<table>
  <thead><tr><th>Nom</th><th>Email</th><th>Role</th><th>Actions</th></tr></thead>
  <tbody>
  <c:forEach var="utilisateur" items="${utilisateurs}">
    <tr>
      <td>${utilisateur.nom}</td>
      <td>${utilisateur.email}</td>
      <td>${utilisateur.role}</td>
      <td>
        <form method="post" style="display:inline">
          <input type="hidden" name="id" value="${utilisateur.id}">
          <input type="hidden" name="action" value="promouvoir">
          <button type="submit">Promouvoir</button>
        </form>
        <form method="post" style="display:inline">
          <input type="hidden" name="id" value="${utilisateur.id}">
          <input type="hidden" name="action" value="supprimer">
          <button type="submit">Supprimer</button>
        </form>
      </td>
    </tr>
  </c:forEach>
  </tbody>
</table>
</body>
</html>
