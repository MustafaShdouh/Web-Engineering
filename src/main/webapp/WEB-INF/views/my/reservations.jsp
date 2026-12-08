<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="lrs" uri="http://se432.edu/lrs" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<t:page title="My reservations" eyebrow="03 · My reservations" active="my-reservations" scripts="reservations.js">

  <div class="page-head">
    <h1>My reservations</h1>
    <a class="btn" href="${ctx}/resources">Find a resource ↗</a>
  </div>

  <nav class="tabs">
    <a class="tab ${tab == 'upcoming' ? 'active' : ''}" href="${ctx}/my/reservations?tab=upcoming">Upcoming</a>
    <a class="tab ${tab == 'history' ? 'active' : ''}" href="${ctx}/my/reservations?tab=history">History</a>
  </nav>

  <c:if test="${not empty featured}">
    <a class="card card-featured card-link" href="${ctx}/my/reservations/view?id=${featured.id}">
      <p class="eyebrow">Next up</p>
      <h2><c:out value="${featured.resourceName}"/> ↗</h2>
      <p class="mono">${lrs:date(featured.startAt)} · ${lrs:time(featured.startAt)} – ${lrs:time(featured.endAt)}</p>
      <p><c:out value="${featured.resourceLocation}"/>
        · <span class="badge badge-${fn:toLowerCase(featured.status)}">${featured.status.label}</span></p>
    </a>
  </c:if>

  <c:if test="${tab == 'history'}">
    <form method="get" action="${ctx}/my/reservations" class="toolbar" data-autosubmit>
      <input type="hidden" name="tab" value="history">
      <label for="status">Status</label>
      <select id="status" name="status">
        <option value="">All</option>
        <c:forEach var="s" items="${statuses}">
          <option value="${s}" ${selectedStatus == s.name() ? 'selected' : ''}><c:out value="${s.label}"/></option>
        </c:forEach>
      </select>
      <button type="submit" class="btn btn-sm">Filter</button>
    </form>
  </c:if>

  <c:choose>
    <c:when test="${empty page.items}">
      <div class="empty">
        <c:choose>
          <c:when test="${tab == 'upcoming'}">No upcoming reservations. <a href="${ctx}/resources">Browse resources ↗</a></c:when>
          <c:otherwise>No past reservations yet.</c:otherwise>
        </c:choose>
      </div>
    </c:when>
    <c:otherwise>
      <table class="table">
        <thead>
          <tr><th>Resource</th><th>Date</th><th>Time</th><th>Purpose type</th><th>Status</th><th></th></tr>
        </thead>
        <tbody>
          <c:forEach var="r" items="${page.items}">
            <tr>
              <td><c:out value="${r.resourceName}"/></td>
              <td class="mono">${lrs:date(r.startAt)}</td>
              <td class="mono">${lrs:time(r.startAt)} – ${lrs:time(r.endAt)}</td>
              <td><c:out value="${r.purposeType.label}"/></td>
              <td><span class="badge badge-${fn:toLowerCase(r.status)}">${r.status.label}</span></td>
              <td class="table-actions">
                <a class="btn btn-sm btn-ghost" href="${ctx}/my/reservations/view?id=${r.id}">View</a>
                <c:if test="${tab == 'upcoming' and r.startAt gt now}">
                  <form method="post" action="${ctx}/my/reservations/cancel" data-confirm="Cancel this reservation?">
                    <t:csrf/>
                    <input type="hidden" name="id" value="${r.id}">
                    <button type="submit" class="btn btn-sm btn-danger">Cancel</button>
                  </form>
                </c:if>
              </td>
            </tr>
          </c:forEach>
        </tbody>
      </table>
      <c:choose>
        <c:when test="${tab == 'history'}">
          <t:pager page="${page}" baseUrl="/my/reservations?tab=history&status=${selectedStatus}"/>
        </c:when>
        <c:otherwise>
          <t:pager page="${page}" baseUrl="/my/reservations?tab=upcoming"/>
        </c:otherwise>
      </c:choose>
    </c:otherwise>
  </c:choose>
</t:page>
