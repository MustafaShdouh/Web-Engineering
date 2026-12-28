<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="lrs" uri="http://se432.edu/lrs" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<t:page title="Training authorizations" eyebrow="11 · Manage resources" active="manage-resources">

  <div class="page-head"><h1>Training · <c:out value="${resource.name}"/></h1></div>

  <div class="card stack">
    <h2>Usage instructions</h2>
    <p class="pre"><c:out value="${resource.usageInstructions}"/></p>
    <c:if test="${not empty resource.trainingNotes}">
      <h2>Training notes</h2>
      <p class="pre"><c:out value="${resource.trainingNotes}"/></p>
    </c:if>
  </div>

  <form method="post" action="${ctx}/manage/resources/training/grant" class="card toolbar">
    <t:csrf/>
    <input type="hidden" name="resourceId" value="${resource.id}">
    <t:field name="email" label="Grant to (user email)" inputType="email" required="true"
             help="Only active students and faculty members can be authorized."/>
    <button type="submit" class="btn btn-primary">Grant</button>
  </form>

  <c:choose>
    <c:when test="${empty authorizations}">
      <div class="empty">Nobody is authorized yet.</div>
    </c:when>
    <c:otherwise>
      <div class="table-wrap">
        <table class="table">
          <thead><tr><th>Name</th><th>Email</th><th>Granted by</th><th>Date</th><th></th></tr></thead>
          <tbody>
            <c:forEach var="a" items="${authorizations}">
              <tr>
                <td><c:out value="${a.userFullName}"/></td>
                <td class="mono"><c:out value="${a.userEmail}"/></td>
                <td><c:out value="${empty a.grantedByName ? '—' : a.grantedByName}"/></td>
                <td class="mono">${lrs:dateTime(a.grantedAt)}</td>
                <td class="table-actions">
                  <form method="post" action="${ctx}/manage/resources/training/revoke"
                        data-confirm="Revoke the authorization of ${fn:escapeXml(a.userFullName)}?">
                    <t:csrf/>
                    <input type="hidden" name="resourceId" value="${resource.id}">
                    <input type="hidden" name="userId" value="${a.userId}">
                    <button type="submit" class="btn btn-sm btn-danger">Revoke</button>
                  </form>
                </td>
              </tr>
            </c:forEach>
          </tbody>
        </table>
      </div>
    </c:otherwise>
  </c:choose>

  <p><a class="btn btn-ghost" href="${ctx}/manage/resources">← Back to resources</a></p>
</t:page>
