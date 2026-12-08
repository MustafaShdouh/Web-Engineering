<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="lrs" uri="http://se432.edu/lrs" %>
<t:page title="New reservation" eyebrow="04 · New reservation" active="my-reservations" scripts="reservation.js">

  <div class="page-head">
    <h1>Reserve <c:out value="${resource.name}"/></h1>
  </div>

  <div class="stack">
    <section class="card">
      <dl class="kv">
        <dt>Resource</dt><dd><c:out value="${resource.name}"/></dd>
        <dt>Type</dt><dd><c:out value="${resource.type.label}"/></dd>
        <dt>Location</dt><dd><c:out value="${resource.location}"/></dd>
        <dt>Operating hours</dt><dd class="mono">${lrs:time(openTime)} – ${lrs:time(closeTime)}</dd>
      </dl>
      <a class="card-link" href="${pageContext.request.contextPath}/resources/view?id=${resource.id}">Resource details ↗</a>
    </section>

    <c:choose>
      <c:when test="${not canReserve}">
        <div class="alert alert-info"><c:out value="${cannotReserveReason}"/></div>
      </c:when>
      <c:otherwise>
        <section class="card">
          <h2>Pick a time</h2>
          <p class="muted">Drag over free cells in the calendar, or choose the date and times below.</p>
          <div class="calendar" data-resource-id="${resource.id}" data-days="7" data-select="true"></div>
        </section>

        <c:if test="${not empty error}">
          <div class="alert alert-error"><c:out value="${error}"/></div>
        </c:if>

        <form method="post" action="${pageContext.request.contextPath}/my/reservations/new" class="card form-grid"
              id="reservation-form" data-resource-id="${resource.id}">
          <t:csrf/>
          <input type="hidden" name="resourceId" value="${resource.id}">

          <div class="field">
            <label for="date">Date</label>
            <input type="date" id="date" name="date" required max="${maxDate}"
                   value="${fn:escapeXml(form.date)}" class="${not empty errors.date ? 'is-invalid' : ''}">
            <c:if test="${not empty errors.date}"><p class="field-error"><c:out value="${errors.date}"/></p></c:if>
          </div>

          <div class="field">
            <label for="startTime">Start time</label>
            <select id="startTime" name="startTime" required class="${not empty errors.startTime ? 'is-invalid' : ''}">
              <option value="">Choose…</option>
              <c:forEach var="t" items="${startTimes}">
                <option value="${t}" ${form.startTime == t ? 'selected' : ''}>${t}</option>
              </c:forEach>
            </select>
            <c:if test="${not empty errors.startTime}"><p class="field-error"><c:out value="${errors.startTime}"/></p></c:if>
          </div>

          <div class="field">
            <label for="endTime">End time</label>
            <select id="endTime" name="endTime" required class="${not empty errors.endTime ? 'is-invalid' : ''}">
              <option value="">Choose…</option>
              <c:forEach var="t" items="${endTimes}">
                <option value="${t}" ${form.endTime == t ? 'selected' : ''}>${t}</option>
              </c:forEach>
            </select>
            <c:if test="${not empty errors.endTime}"><p class="field-error"><c:out value="${errors.endTime}"/></p></c:if>
          </div>

          <div class="field">
            <label for="purposeType">Purpose type</label>
            <select id="purposeType" name="purposeType" required class="${not empty errors.purposeType ? 'is-invalid' : ''}">
              <option value="">Choose…</option>
              <c:forEach var="p" items="${purposeTypes}">
                <option value="${p}" ${form.purposeType == p.name() ? 'selected' : ''}><c:out value="${p.label}"/></option>
              </c:forEach>
            </select>
            <c:if test="${not empty errors.purposeType}"><p class="field-error"><c:out value="${errors.purposeType}"/></p></c:if>
          </div>

          <div class="field">
            <label for="purpose">Purpose</label>
            <textarea id="purpose" name="purpose" required minlength="3" maxlength="255" rows="3"
                      class="${not empty errors.purpose ? 'is-invalid' : ''}"><c:out value="${form.purpose}"/></textarea>
            <p class="help">3 to 255 characters.</p>
            <c:if test="${not empty errors.purpose}"><p class="field-error"><c:out value="${errors.purpose}"/></p></c:if>
          </div>

          <div class="row">
            <button type="submit" class="btn btn-primary">Submit request</button>
            <span id="availability" class="muted" aria-live="polite"></span>
          </div>
        </form>
      </c:otherwise>
    </c:choose>
  </div>
</t:page>
