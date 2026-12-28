<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%-- Error page 500 (owner S2). Never prints exception details. --%>
<t:page title="Server error" eyebrow="500 · Server error" narrow="true">
  <div class="page-head"><h1>Server error</h1></div>
  <div class="card stack">
    <p>Something went wrong on our side. Please try again in a moment.</p>
    <p><a class="btn btn-primary" href="${pageContext.request.contextPath}/">Go to the home page ↗</a></p>
  </div>
</t:page>
