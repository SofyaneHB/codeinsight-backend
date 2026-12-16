<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="fr">
<head>
  <meta charset="UTF-8">
  <title>CodeInsight AI - Supervision</title>
  <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/style.css">
</head>
<body>
<h1>Supervision de la plateforme</h1>
<p>Vue d'ensemble de l'activité et de l'état des analyses.</p>
<p><a href="${pageContext.request.contextPath}/admin/utilisateurs">Gérer les utilisateurs</a></p>

<section aria-label="Activité de la plateforme">
  <h2>Activité</h2>
  <ul>
    <li>Utilisateurs : <c:out value="${indicateurs.nombreUtilisateurs}"/></li>
    <li>Projets : <c:out value="${indicateurs.nombreProjets}"/></li>
    <li>Analyses : <c:out value="${indicateurs.nombreAnalyses}"/></li>
  </ul>
</section>

<section aria-label="Analyses par statut">
  <h2>Analyses par statut</h2>
  <table>
    <thead><tr><th>Statut</th><th>Nombre</th></tr></thead>
    <tbody>
    <c:forEach var="statut" items="${indicateurs.analysesParStatut}">
      <tr>
        <td><c:out value="${statut.key}"/></td>
        <td><c:out value="${statut.value}"/></td>
      </tr>
    </c:forEach>
    </tbody>
  </table>
</section>

<section aria-label="Échecs récents">
  <h2>Échecs récents (maximum 5)</h2>
  <c:choose>
    <c:when test="${empty indicateurs.echecsRecents}">
      <p>Aucun échec récent.</p>
    </c:when>
    <c:otherwise>
      <table>
        <thead><tr><th>Analyse</th><th>Date</th><th>Projet</th><th>Détail</th></tr></thead>
        <tbody>
        <c:forEach var="echec" items="${indicateurs.echecsRecents}">
          <tr>
            <td><c:out value="${echec.id}"/></td>
            <td><c:out value="${echec.dateAnalyse}"/></td>
            <td><c:out value="${echec.projetNom}"/></td>
            <td><c:out value="${echec.erreur}"/></td>
          </tr>
        </c:forEach>
        </tbody>
      </table>
    </c:otherwise>
  </c:choose>
</section>
</body>
</html>
