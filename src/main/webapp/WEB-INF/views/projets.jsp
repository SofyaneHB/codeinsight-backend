<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="fr">
<head><meta charset="UTF-8"><title>CodeInsight AI - Mes projets</title>
<link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/style.css"></head>
<body>
<h1>Mes projets</h1>
<a href="${pageContext.request.contextPath}/projets/import">Importer un projet</a>
<c:forEach var="projet" items="${projets}">
  <section>
    <h2>${projet.nom}</h2>
    <p>Importe le ${projet.dateCreation}</p>
    <form method="post" action="${pageContext.request.contextPath}/analyses">
      <input type="hidden" name="projetId" value="${projet.id}">
      <button type="submit">Lancer une analyse</button>
    </form>
  </section>
</c:forEach>
<c:if test="${empty projets}"><p>Aucun projet importe.</p></c:if>
</body>
</html>
