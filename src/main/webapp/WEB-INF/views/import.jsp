<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<!DOCTYPE html>
<html lang="fr">
<head><meta charset="UTF-8"><title>CodeInsight AI - Importer un projet</title>
<link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/style.css"></head>
<body>
<h1>Importer un projet</h1>
<form method="post" enctype="multipart/form-data">
  <input type="text" name="nom" placeholder="Nom du projet" required>
  <input type="file" name="archive" accept=".zip" required>
  <button type="submit">Importer</button>
</form>
</body>
</html>
