<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%-- Error page 400 (owner S2). Never prints exception details. --%>
<t:page title="Bad request" eyebrow="400 · Bad request" narrow="true">
  <div class="page-head"><h1>Bad request</h1></div>
  <div class="card stack">
    <p>Something in that request was not valid.</p>
    <p><a class="btn btn-primary" href="${pageContext.request.contextPath}/">Go to the home page ↗</a></p>
  </div>
</t:page>
