<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="lrs" uri="http://se432.edu/lrs" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="r" value="${reservation}"/>
<t:page title="Reservation" eyebrow="04 · Reservation" active="my-reservations">

  <div class="page-head">
    <h1><c:out value="${r.resourceName}"/></h1>
    <span class="badge badge-${fn:toLowerCase(r.status)}">${r.status.label}</span>
  </div>

  <div class="stack">
    <c:if test="${r.status == 'REJECTED'}">
      <div class="alert alert-error">
        <strong>Rejected:</strong> <c:out value="${r.rejectionReason}"/>
      </div>
    </c:if>

    <section class="card">
      <dl class="kv">
        <dt>Resource</dt>
        <dd><a href="${ctx}/resources/view?id=${r.resourceId}"><c:out value="${r.resourceName}"/> ↗</a></dd>
        <dt>Type</dt><dd><c:out value="${r.resourceType.label}"/></dd>
        <dt>Location</dt><dd><c:out value="${r.resourceLocation}"/></dd>
        <dt>Date</dt><dd class="mono">${lrs:date(r.startAt)}</dd>
        <dt>Time</dt><dd class="mono">${lrs:time(r.startAt)} – ${lrs:time(r.endAt)}</dd>
        <dt>Purpose type</dt><dd><c:out value="${r.purposeType.label}"/></dd>
        <dt>Purpose</dt><dd><c:out value="${r.purpose}"/></dd>
        <dt>Status</dt><dd><span class="badge badge-${fn:toLowerCase(r.status)}">${r.status.label}</span></dd>
        <dt>Requested</dt><dd class="mono">${lrs:dateTime(r.createdAt)}</dd>
      </dl>
    </section>

    <c:if test="${canCancel}">
      <form method="post" action="${ctx}/my/reservations/cancel" data-confirm="Cancel this reservation?">
        <t:csrf/>
        <input type="hidden" name="id" value="${r.id}">
        <button type="submit" class="btn btn-danger">Cancel reservation</button>
      </form>
    </c:if>

    <section class="card">
      <h2>History</h2>
      <ol class="stack">
        <c:forEach var="h" items="${history}">
          <li>
            <span class="badge badge-${fn:toLowerCase(h.toStatus)}">${h.toStatus.label}</span>
            <span class="mono muted">${lrs:dateTime(h.changedAt)}</span>
            <c:if test="${not empty h.actorName}"> · <c:out value="${h.actorName}"/></c:if>
            <c:if test="${not empty h.note}"><p><c:out value="${h.note}"/></p></c:if>
          </li>
        </c:forEach>
      </ol>
    </section>

    <a class="btn btn-ghost" href="${ctx}/my/reservations">← My reservations</a>
  </div>
</t:page>
