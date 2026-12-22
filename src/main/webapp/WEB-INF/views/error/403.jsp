<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%-- Error page 403 (owner S2). Never prints exception details. --%>
<t:page title="Forbidden" eyebrow="403 · Forbidden" narrow="true">
  <div class="page-head"><h1>Forbidden</h1></div>
  <div class="card stack">
    <p>You do not have permission to open this page.</p>
    <p><a class="btn btn-primary" href="${pageContext.request.contextPath}/">Go to the home page ↗</a></p>
  </div>
</t:page>
