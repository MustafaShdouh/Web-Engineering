<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="title" required="true" %>
<%@ attribute name="eyebrow" required="true" %>
<%@ attribute name="active" required="false" %>
<%@ attribute name="narrow" required="false" type="java.lang.Boolean" %>
<%@ attribute name="scripts" required="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%-- Base layout of every LabRes page (owner S2). Usage:
     <t:page title="My reservations" eyebrow="03 · My reservations" active="my-reservations" scripts="reservations.js"> --%>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="me" value="${sessionScope.currentUser}"/>
<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1">
  <meta name="theme-color" content="#161514">
  <title><c:out value="${pageScope.title}"/> · LabRes</title>
  <link rel="stylesheet" href="${ctx}/static/css/app.css">
  <link rel="stylesheet" href="${ctx}/static/css/calendar.css">
</head>
<body data-ctx="${ctx}">
<header class="topbar">
  <a class="mono wordmark" href="${ctx}/">LabRes</a>
  <c:if test="${not empty me}">
    <nav class="nav" aria-label="Main">
      <c:choose>
        <c:when test="${me.role == 'STUDENT' or me.role == 'FACULTY'}">
          <a href="${ctx}/resources" class="${pageScope.active == 'resources' ? 'active' : ''}">Resources</a>
          <a href="${ctx}/my/reservations" class="${pageScope.active == 'my-reservations' ? 'active' : ''}">My reservations</a>
        </c:when>
        <c:when test="${me.role == 'LAB_ADMIN'}">
          <a href="${ctx}/manage/reservations" class="${pageScope.active == 'manage-reservations' ? 'active' : ''}">Reservations</a>
          <a href="${ctx}/manage/resources" class="${pageScope.active == 'manage-resources' ? 'active' : ''}">Resources</a>
          <a href="${ctx}/manage/stats" class="${pageScope.active == 'stats' ? 'active' : ''}">Statistics</a>
          <a href="${ctx}/resources" class="${pageScope.active == 'resources' ? 'active' : ''}">Browse</a>
        </c:when>
        <c:when test="${me.role == 'SYS_ADMIN'}">
          <a href="${ctx}/admin/users" class="${pageScope.active == 'users' ? 'active' : ''}">Users</a>
          <a href="${ctx}/admin/faculties" class="${pageScope.active == 'orgs' ? 'active' : ''}">Organisation</a>
          <a href="${ctx}/admin/categories" class="${pageScope.active == 'categories' ? 'active' : ''}">Categories</a>
          <a href="${ctx}/admin/settings" class="${pageScope.active == 'settings' ? 'active' : ''}">Settings</a>
          <a href="${ctx}/manage/resources" class="${pageScope.active == 'manage-resources' ? 'active' : ''}">Resources</a>
          <a href="${ctx}/manage/reservations" class="${pageScope.active == 'manage-reservations' ? 'active' : ''}">Reservations</a>
          <a href="${ctx}/manage/stats" class="${pageScope.active == 'stats' ? 'active' : ''}">Statistics</a>
        </c:when>
      </c:choose>
      <a href="${ctx}/profile" class="${pageScope.active == 'profile' ? 'active' : ''}">Profile</a>
    </nav>
    <div class="row user-box">
      <span class="user-name"><c:out value="${me.fullName}"/></span>
      <span class="badge badge-role"><c:out value="${me.role.label}"/></span>
      <form method="post" action="${ctx}/logout">
        <t:csrf/>
        <button type="submit" class="btn btn-sm">Logout</button>
      </form>
    </div>
  </c:if>
</header>

<main class="${pageScope.narrow ? 'container-narrow' : 'container'}">
  <p class="eyebrow">// <c:out value="${pageScope.eyebrow}"/></p>

  <c:if test="${not empty sessionScope.flash}">
    <div class="alert alert-${sessionScope.flash.type}" role="status"><c:out value="${sessionScope.flash.message}"/></div>
    <c:remove var="flash" scope="session"/>
  </c:if>
  <c:if test="${not empty requestScope.error}">
    <div class="alert alert-error" role="alert"><c:out value="${requestScope.error}"/></div>
  </c:if>

  <jsp:doBody/>
</main>

<footer class="footer">© 2026 LabRes · SE432</footer>

<script src="${ctx}/static/js/app.js"></script>
<script src="${ctx}/static/js/calendar.js"></script>
<c:if test="${not empty pageScope.scripts}">
  <c:forEach var="s" items="${fn:split(pageScope.scripts, ',')}">
    <script src="${ctx}/static/js/${fn:trim(s)}"></script>
  </c:forEach>
</c:if>
</body>
</html>
