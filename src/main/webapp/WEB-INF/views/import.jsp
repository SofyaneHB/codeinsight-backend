<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="fr">
<head><meta charset="UTF-8"><title>CodeInsight AI - Importer un projet</title>
<link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/style.css"></head>
<body>
<h1>Importer un projet</h1>
<c:if test="${not empty erreur}">
  <p class="erreur" role="alert"><c:out value="${erreur}"/></p>
</c:if>

<section>
  <h2>Importer une archive ZIP</h2>
  <form method="post" enctype="multipart/form-data">
    <input type="hidden" name="sourceType" value="zip">
    <label for="zip-nom">Nom du projet</label>
    <input id="zip-nom" type="text" name="nom" required>
    <label for="archive">Archive (.zip), 50 Mo maximum</label>
    <input id="archive" type="file" name="archive" accept=".zip" required>
    <button type="submit">Importer le ZIP</button>
  </form>
</section>

<hr>

<section>
  <h2>Cloner depuis GitHub</h2>
  <p>Indiquez un depot Java/Jakarta EE accessible au serveur. L'analyse demarre apres le clonage.</p>
  <form method="post">
    <input type="hidden" name="sourceType" value="github">
    <label for="github-nom">Nom du projet (facultatif)</label>
    <input id="github-nom" type="text" name="nom" maxlength="255"
           value="<c:out value='${nom}'/>" placeholder="Par defaut : proprietaire/depot">
    <label for="github-url">URL du depot GitHub</label>
    <input id="github-url" type="url" name="url" required
           value="<c:out value='${url}'/>" placeholder="https://github.com/proprietaire/depot">
    <label for="github-branche">Branche ou tag (facultatif)</label>
    <input id="github-branche" type="text" name="branche"
           value="<c:out value='${branche}'/>" placeholder="main">
    <button type="submit">Cloner et analyser</button>
  </form>
</section>

<p><a href="${pageContext.request.contextPath}/projets">Retour aux projets</a></p>
</body>
</html>
