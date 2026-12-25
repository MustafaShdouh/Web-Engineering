<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<t:page title="Log in" eyebrow="00 · Login" narrow="true">
  <div class="page-head"><h1>Log in</h1></div>

  <form method="post" action="${ctx}/login" class="card stack">
    <t:csrf/>
    <input type="hidden" name="next" value="${fn:escapeXml(form.next)}">
    <t:field name="email" label="University email" inputType="email" required="true" maxlength="160"/>
    <t:field name="password" label="Password" inputType="password" required="true"/>
    <button type="submit" class="btn btn-primary">Log in</button>
  </form>

  <p class="muted">No account yet? <a href="${ctx}/register">Register</a></p>
</t:page>
