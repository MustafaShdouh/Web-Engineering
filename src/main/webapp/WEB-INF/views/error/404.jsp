<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%-- Error page 404 (owner S2). Never prints exception details. --%>
<t:page title="Not found" eyebrow="404 · Not found" narrow="true">
  <div class="page-head"><h1>Not found</h1></div>
  <div class="card stack">
    <p>This page does not exist, or you cannot see it.</p>
    <p><a class="btn btn-primary" href="${pageContext.request.contextPath}/">Go to the home page ↗</a></p>
  </div>
</t:page>
