<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="lrs" uri="http://se432.edu/lrs" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<t:page title="Statistics" eyebrow="13 · Statistics" active="stats" scripts="stats.js">

  <div class="page-head"><h1>Statistics</h1></div>

  <form method="get" action="${ctx}/manage/stats" class="toolbar">
    <t:field name="from" label="From" inputType="date"/>
    <t:field name="to" label="To" inputType="date"/>
    <button type="submit" class="btn">Show</button>
  </form>

  <c:if test="${not empty stats}">
    <div class="card-grid stats-cards">
      <div class="card"><p class="eyebrow">Total reservations</p><p class="stat mono">${stats.total}</p></div>
      <div class="card"><p class="eyebrow">Pending</p><p class="stat mono">${pendingCount}</p></div>
      <div class="card"><p class="eyebrow">Approval rate</p><p class="stat mono"><fmt:formatNumber value="${stats.approvalRate}" minFractionDigits="1" maxFractionDigits="1"/>%</p></div>
      <div class="card"><p class="eyebrow">Average duration</p><p class="stat mono">${lrs:hours(stats.averageDurationHours)}</p></div>
    </div>

    <h2>Reservations by status</h2>
    <div class="table-wrap">
      <table class="table">
        <thead><tr><th>Status</th><th>Count</th></tr></thead>
        <tbody>
          <c:forEach var="s" items="${statuses}">
            <tr>
              <td><span class="badge badge-${fn:toLowerCase(s)}"><c:out value="${s.label}"/></span></td>
              <td class="mono">${stats.countsByStatus[s]}</td>
            </tr>
          </c:forEach>
        </tbody>
      </table>
    </div>
  </c:if>

  <h2>Utilization</h2>
  <c:choose>
    <c:when test="${empty rows}">
      <div class="empty">No resources in this scope.</div>
    </c:when>
    <c:otherwise>
      <div class="table-wrap">
        <table class="table sortable" id="utilization">
          <thead>
            <tr>
              <th data-sort="text">Name</th><th data-sort="text">Type</th><th data-sort="number">Reservations</th>
              <th data-sort="number">Reserved hours</th><th data-sort="number">Open hours</th><th data-sort="number">Utilization</th>
            </tr>
          </thead>
          <tbody>
            <c:forEach var="u" items="${rows}">
              <tr>
                <td><c:out value="${u.resourceName}"/></td>
                <td><c:out value="${u.resourceType.label}"/></td>
                <td class="mono" data-value="${u.reservationCount}">${u.reservationCount}</td>
                <td class="mono" data-value="${u.reservedHours}">${lrs:hours(u.reservedHours)}</td>
                <td class="mono" data-value="${u.openHours}">${lrs:hours(u.openHours)}</td>
                <td data-value="${u.utilizationPercent}">
                  <div class="row">
                    <span class="mono"><fmt:formatNumber value="${u.utilizationPercent}" minFractionDigits="1" maxFractionDigits="1"/>%</span>
                    <div class="bar" aria-hidden="true"><div class="bar-fill" style="width: ${u.utilizationPercent > 100 ? 100 : u.utilizationPercent}%"></div></div>
                  </div>
                </td>
              </tr>
            </c:forEach>
          </tbody>
        </table>
      </div>
    </c:otherwise>
  </c:choose>
</t:page>
