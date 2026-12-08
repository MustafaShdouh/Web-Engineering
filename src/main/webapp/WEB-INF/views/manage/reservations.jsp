<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="lrs" uri="http://se432.edu/lrs" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<t:page title="Manage reservations" eyebrow="10 · Manage reservations" active="manage-reservations" scripts="reservations.js">

  <div class="page-head">
    <h1>Reservations</h1>
  </div>

  <c:if test="${not empty error}">
    <div class="alert alert-error"><c:out value="${error}"/></div>
  </c:if>

  <form method="get" action="${ctx}/manage/reservations" class="toolbar" data-autosubmit>
    <div class="field">
      <label for="status">Status</label>
      <select id="status" name="status">
        <option value="ALL" ${selectedStatus == 'ALL' ? 'selected' : ''}>All</option>
        <c:forEach var="s" items="${statuses}">
          <option value="${s}" ${selectedStatus == s.name() ? 'selected' : ''}><c:out value="${s.label}"/></option>
        </c:forEach>
      </select>
    </div>
    <div class="field">
      <label for="resourceId">Resource</label>
      <select id="resourceId" name="resourceId">
        <option value="">All resources</option>
        <c:forEach var="res" items="${scopeResources}">
          <option value="${res.id}" ${res.id == selectedResourceId ? 'selected' : ''}><c:out value="${res.name}"/></option>
        </c:forEach>
      </select>
    </div>
    <div class="field">
      <label for="from">From</label>
      <input type="date" id="from" name="from" value="${fn:escapeXml(form.from)}">
    </div>
    <div class="field">
      <label for="to">To</label>
      <input type="date" id="to" name="to" value="${fn:escapeXml(form.to)}">
    </div>
    <div class="field">
      <label for="q">Search</label>
      <input type="search" id="q" name="q" placeholder="Resource, name or email" value="${fn:escapeXml(form.q)}">
    </div>
    <button type="submit" class="btn">Filter</button>
  </form>

  <c:choose>
    <c:when test="${empty page.items}">
      <div class="empty">No reservations match these filters.</div>
    </c:when>
    <c:otherwise>
      <table class="table">
        <thead>
          <tr><th>Requester</th><th>Resource</th><th>Date</th><th>Time</th><th>Purpose</th><th>Status</th><th></th></tr>
        </thead>
        <tbody>
          <c:forEach var="r" items="${page.items}">
            <tr>
              <td><c:out value="${r.userFullName}"/><br><span class="muted mono"><c:out value="${r.userEmail}"/></span></td>
              <td><c:out value="${r.resourceName}"/></td>
              <td class="mono">${lrs:date(r.startAt)}</td>
              <td class="mono">${lrs:time(r.startAt)} – ${lrs:time(r.endAt)}</td>
              <td><c:out value="${r.purposeType.label}"/><br><span class="muted"><c:out value="${r.purpose}"/></span></td>
              <td><span class="badge badge-${fn:toLowerCase(r.status)}">${r.status.label}</span></td>
              <td class="table-actions">
                <a class="btn btn-sm btn-ghost" href="${ctx}/manage/reservations/view?id=${r.id}">View</a>
                <c:if test="${r.status == 'PENDING' and r.startAt gt now}">
                  <form method="post" action="${ctx}/manage/reservations/approve">
                    <t:csrf/>
                    <input type="hidden" name="id" value="${r.id}">
                    <input type="hidden" name="version" value="${r.version}">
                    <button type="submit" class="btn btn-sm btn-primary">Approve</button>
                  </form>
                </c:if>
              </td>
            </tr>
          </c:forEach>
        </tbody>
      </table>
      <t:pager page="${page}" baseUrl="${pagerBase}"/>
    </c:otherwise>
  </c:choose>
</t:page>
