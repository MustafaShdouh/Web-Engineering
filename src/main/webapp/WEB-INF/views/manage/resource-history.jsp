<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="lrs" uri="http://se432.edu/lrs" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<t:page title="Reservation history" eyebrow="11 · Manage resources" active="manage-resources">

  <div class="page-head"><h1>Reservation history</h1></div>

  <div class="card">
    <dl class="kv">
      <dt>Resource</dt><dd><c:out value="${resource.name}"/></dd>
      <dt>Type</dt><dd><c:out value="${resource.type.label}"/></dd>
      <dt>Department</dt><dd><c:out value="${resource.departmentName}"/></dd>
      <dt>Location</dt><dd><c:out value="${resource.location}"/></dd>
      <dt>Status</dt><dd><span class="badge badge-${fn:toLowerCase(resource.status)}"><c:out value="${resource.status.label}"/></span></dd>
    </dl>
  </div>

  <c:choose>
    <c:when test="${empty page.items}">
      <div class="empty">This resource has no reservations yet.</div>
    </c:when>
    <c:otherwise>
      <div class="table-wrap">
        <table class="table">
          <thead><tr><th>Date</th><th>Time</th><th>User</th><th>Purpose</th><th>Status</th><th></th></tr></thead>
          <tbody>
            <c:forEach var="r" items="${page.items}">
              <tr>
                <td class="mono">${lrs:date(r.startAt)}</td>
                <td class="mono">${lrs:time(r.startAt)} – ${lrs:time(r.endAt)}</td>
                <td><c:out value="${r.userFullName}"/><br><span class="muted mono"><c:out value="${r.userEmail}"/></span></td>
                <td><c:out value="${r.purposeType.label}"/></td>
                <td><span class="badge badge-${fn:toLowerCase(r.status)}"><c:out value="${r.status.label}"/></span></td>
                <td class="table-actions"><a class="btn btn-sm btn-ghost" href="${ctx}/manage/reservations/view?id=${r.id}">View ↗</a></td>
              </tr>
            </c:forEach>
          </tbody>
        </table>
      </div>
      <t:pager page="${page}" baseUrl="${pagerBase}"/>
    </c:otherwise>
  </c:choose>

  <p><a class="btn btn-ghost" href="${ctx}/manage/resources">← Back to resources</a></p>
</t:page>
