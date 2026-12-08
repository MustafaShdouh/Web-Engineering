<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="lrs" uri="http://se432.edu/lrs" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="r" value="${reservation}"/>
<t:page title="Reservation" eyebrow="10 · Manage reservations" active="manage-reservations">

  <div class="page-head">
    <h1><c:out value="${r.resourceName}"/></h1>
    <span class="badge badge-${fn:toLowerCase(r.status)}">${r.status.label}</span>
  </div>

  <div class="stack">
    <div class="card-grid">
      <section class="card">
        <h2>Reservation</h2>
        <dl class="kv">
          <dt>Resource</dt><dd><c:out value="${r.resourceName}"/> · <c:out value="${r.resourceType.label}"/></dd>
          <dt>Location</dt><dd><c:out value="${r.resourceLocation}"/></dd>
          <dt>Date</dt><dd class="mono">${lrs:date(r.startAt)}</dd>
          <dt>Time</dt><dd class="mono">${lrs:time(r.startAt)} – ${lrs:time(r.endAt)}</dd>
          <dt>Purpose type</dt><dd><c:out value="${r.purposeType.label}"/></dd>
          <dt>Purpose</dt><dd><c:out value="${r.purpose}"/></dd>
          <dt>Status</dt><dd><span class="badge badge-${fn:toLowerCase(r.status)}">${r.status.label}</span></dd>
          <c:if test="${r.status == 'REJECTED'}">
            <dt>Rejection reason</dt><dd><c:out value="${r.rejectionReason}"/></dd>
          </c:if>
          <dt>Requested</dt><dd class="mono">${lrs:dateTime(r.createdAt)}</dd>
        </dl>
      </section>
      <section class="card">
        <h2>Requester</h2>
        <dl class="kv">
          <dt>Name</dt><dd><c:out value="${r.userFullName}"/></dd>
          <dt>Email</dt><dd><a href="mailto:${fn:escapeXml(r.userEmail)}"><c:out value="${r.userEmail}"/> ↗</a></dd>
        </dl>
      </section>
    </div>

    <section class="card">
      <h2>Week of ${lrs:date(weekStart)}</h2>
      <div class="calendar" data-resource-id="${r.resourceId}" data-days="7" data-from="${weekStart}"></div>
    </section>

    <c:if test="${actions.approve or actions.reject or actions.complete or actions.cancel}">
      <section class="card stack">
        <h2>Actions</h2>
        <div class="row">
          <c:if test="${actions.approve}">
            <form method="post" action="${ctx}/manage/reservations/approve">
              <t:csrf/>
              <input type="hidden" name="id" value="${r.id}">
              <input type="hidden" name="version" value="${r.version}">
              <button type="submit" class="btn btn-primary">Approve</button>
            </form>
          </c:if>
          <c:if test="${actions.complete}">
            <form method="post" action="${ctx}/manage/reservations/complete">
              <t:csrf/>
              <input type="hidden" name="id" value="${r.id}">
              <input type="hidden" name="version" value="${r.version}">
              <button type="submit" class="btn">Mark as completed</button>
            </form>
          </c:if>
        </div>

        <c:if test="${actions.reject}">
          <form method="post" action="${ctx}/manage/reservations/reject" class="form-grid">
            <t:csrf/>
            <input type="hidden" name="id" value="${r.id}">
            <input type="hidden" name="version" value="${r.version}">
            <div class="field">
              <label for="reject-reason">Rejection reason</label>
              <textarea id="reject-reason" name="reason" rows="2" required minlength="3" maxlength="500"
                        class="${failedAction == 'reject' and not empty errors.reason ? 'is-invalid' : ''}"><c:if test="${failedAction == 'reject'}"><c:out value="${form.reason}"/></c:if></textarea>
              <c:if test="${failedAction == 'reject' and not empty errors.reason}">
                <p class="field-error"><c:out value="${errors.reason}"/></p>
              </c:if>
            </div>
            <button type="submit" class="btn btn-danger">Reject</button>
          </form>
        </c:if>

        <c:if test="${actions.cancel}">
          <form method="post" action="${ctx}/manage/reservations/cancel" class="form-grid"
                data-confirm="Cancel this reservation?">
            <t:csrf/>
            <input type="hidden" name="id" value="${r.id}">
            <input type="hidden" name="version" value="${r.version}">
            <div class="field">
              <label for="cancel-reason">Cancellation reason</label>
              <textarea id="cancel-reason" name="reason" rows="2" required minlength="3" maxlength="500"
                        class="${failedAction == 'cancel' and not empty errors.reason ? 'is-invalid' : ''}"><c:if test="${failedAction == 'cancel'}"><c:out value="${form.reason}"/></c:if></textarea>
              <c:if test="${failedAction == 'cancel' and not empty errors.reason}">
                <p class="field-error"><c:out value="${errors.reason}"/></p>
              </c:if>
            </div>
            <button type="submit" class="btn btn-danger">Cancel reservation</button>
          </form>
        </c:if>
      </section>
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

    <a class="btn btn-ghost" href="${ctx}/manage/reservations">← Reservations</a>
  </div>
</t:page>
