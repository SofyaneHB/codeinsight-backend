<%@ page contentType="text/html;charset=UTF-8" language="java" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="fr">
<head><meta charset="UTF-8"><title>CodeInsight AI - Analyse</title>
<c:if test="${not empty analyse and (analyse.statut eq 'EN_ATTENTE' or analyse.statut eq 'EN_COURS')}">
  <meta http-equiv="refresh" content="3">
</c:if>
<link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/style.css"></head>
<body>
<h1>Analyse</h1>
<c:if test="${not empty analyse}">
  <h2>Projet : ${analyse.projet.nom}</h2>
  <p>Statut : ${analyse.statut}</p>
  <c:if test="${analyse.statut eq 'EN_ATTENTE' or analyse.statut eq 'EN_COURS'}">
    <p>Analyse en cours. Cette page s'actualise automatiquement.</p>
  </c:if>
  <c:if test="${not empty analyse.scoreGlobal}">
    <p>Score global : ${analyse.scoreGlobal} / 100</p>
  </c:if>
  <h3>Problemes detectes</h3>
  <ul>
    <c:forEach var="probleme" items="${analyse.problemes}">
      <li>[${probleme.gravite}] ${probleme.categorie} - ${probleme.fichier}:${probleme.ligne} ${probleme.message}</li>
    </c:forEach>
  </ul>
  <c:if test="${not empty analyse.syntheseIA}">
    <h3>Synthese IA</h3>
    <div class="synthese-ia">${syntheseIAHtml}</div>
  </c:if>
  <c:if test="${analyse.statut eq 'TERMINEE'}">
    <a href="${pageContext.request.contextPath}/rapports/${analyse.id}/pdf">Telecharger le PDF</a>
    <img alt="QR code du rapport"
         src="${pageContext.request.contextPath}/rapports/${analyse.id}/qr">
  </c:if>
</c:if>
<c:if test="${not empty analyses}">
  <h2>Historique</h2>
  <ul>
    <c:forEach var="item" items="${analyses}">
      <li>
        <a href="${pageContext.request.contextPath}/analyses?id=${item.id}">
          ${item.dateAnalyse} - ${item.statut} - ${item.scoreGlobal}
        </a>
      </li>
    </c:forEach>
  </ul>
</c:if>
<c:if test="${not empty erreur}"><p class="erreur"><c:out value="${erreur}"/></p></c:if>
</body>
</html>
