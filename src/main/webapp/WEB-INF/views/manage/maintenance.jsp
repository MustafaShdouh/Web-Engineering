<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="lrs" uri="http://se432.edu/lrs" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>

<t:page title="Maintenance — ${resource.name}" eyebrow="12 · Maintenance"
        active="manage-resources" scripts="maintenance.js">
    <div class="stack">
        <div class="row toolbar">
            <div class="stack">
                <h2><c:out value="${resource.name}"/></h2>
                <p class="muted">
                    <c:out value="${resource.type.label}"/> &middot;
                    <c:out value="${resource.departmentName}"/> &middot;
                    <c:out value="${resource.location}"/>
                </p>
            </div>
            <div class="row">
                <span class="badge badge-${fn:toLowerCase(resource.status)}">
                    <c:out value="${resource.status.label}"/>
                </span>
                <a class="btn btn-sm"
                   href="${pageContext.request.contextPath}/resources/view?id=${resource.id}">
                    View resource
                </a>
                <a class="btn btn-sm"
                   href="${pageContext.request.contextPath}/manage/reservations?resourceId=${resource.id}">
                    Reservations
                </a>
            </div>
        </div>

        <section class="card stack">
            <h2>Schedule maintenance window</h2>

            <c:if test="${not empty error}">
                <div class="alert alert-error stack">
                    <p><c:out value="${error}"/></p>
                    <c:if test="${conflictCode == 'RESERVATIONS_EXIST'}">
                        <div class="row">
                            <a class="btn btn-sm"
                               href="${pageContext.request.contextPath}/manage/reservations?resourceId=${resource.id}">
                                View reservations
                            </a>
                        </div>
                    </c:if>
                </div>
            </c:if>

            <form method="post"
                  action="${pageContext.request.contextPath}/manage/maintenance/new"
                  class="stack">
                <t:csrf/>
                <input type="hidden" name="resourceId" value="${resource.id}">
                <c:if test="${includePast}">
                    <input type="hidden" name="includePast" value="true">
                </c:if>

                <div class="form-grid">
                    <div class="field">
                        <label for="m-start-date">Start date</label>
                        <input id="m-start-date" name="startDate" type="date" required
                               value="${fn:escapeXml(form['startDate'])}"
                               class="${not empty errors['startDate'] ? 'is-invalid' : ''}">
                        <c:if test="${not empty errors['startDate']}">
                            <span class="field-error"><c:out value="${errors['startDate']}"/></span>
                        </c:if>
                    </div>

                    <div class="field">
                        <label for="m-start-time">Start time</label>
                        <input id="m-start-time" name="startTime" type="time" step="900" required
                               value="${fn:escapeXml(form['startTime'])}"
                               class="${not empty errors['startTime'] ? 'is-invalid' : ''}">
                        <c:if test="${not empty errors['startTime']}">
                            <span class="field-error"><c:out value="${errors['startTime']}"/></span>
                        </c:if>
                    </div>

                    <div class="field">
                        <label for="m-end-date">End date</label>
                        <input id="m-end-date" name="endDate" type="date" required
                               value="${fn:escapeXml(form['endDate'])}"
                               class="${not empty errors['endDate'] ? 'is-invalid' : ''}">
                        <c:if test="${not empty errors['endDate']}">
                            <span class="field-error"><c:out value="${errors['endDate']}"/></span>
                        </c:if>
                    </div>

                    <div class="field">
                        <label for="m-end-time">End time</label>
                        <input id="m-end-time" name="endTime" type="time" step="900" required
                               value="${fn:escapeXml(form['endTime'])}"
                               class="${not empty errors['endTime'] ? 'is-invalid' : ''}">
                        <c:if test="${not empty errors['endTime']}">
                            <span class="field-error"><c:out value="${errors['endTime']}"/></span>
                        </c:if>
                    </div>
                </div>

                <div class="field">
                    <label for="m-reason">Reason</label>
                    <textarea id="m-reason" name="reason" rows="3" minlength="3" maxlength="255" required
                              placeholder="e.g., Calibration and safety inspection"
                              class="${not empty errors['reason'] ? 'is-invalid' : ''}"><c:out value="${form['reason']}"/></textarea>
                    <c:if test="${not empty errors['reason']}">
                        <span class="field-error"><c:out value="${errors['reason']}"/></span>
                    </c:if>
                    <p class="help">
                        15-minute boundary, start in the future, multi-day windows allowed.
                        <span id="m-reason-count" class="mono muted">0 / 255</span>
                    </p>
                </div>

                <div class="row">
                    <button type="submit" class="btn btn-primary">Schedule maintenance</button>
                </div>
            </form>
        </section>

        <section class="card stack">
            <h2>Availability calendar</h2>
            <p class="help">Select a free slot on the calendar to prefill the form above, or enter dates manually for multi-day windows.</p>
            <div class="calendar"
                 data-resource-id="${resource.id}"
                 data-days="7"
                 data-select="true"></div>
        </section>

        <section class="card stack">
            <div class="row toolbar">
                <h2>Maintenance windows</h2>
                <c:choose>
                    <c:when test="${includePast}">
                        <a class="btn btn-sm btn-ghost"
                           href="${pageContext.request.contextPath}/manage/maintenance?resourceId=${resource.id}">
                            Hide past
                        </a>
                    </c:when>
                    <c:otherwise>
                        <a class="btn btn-sm btn-ghost"
                           href="${pageContext.request.contextPath}/manage/maintenance?resourceId=${resource.id}&amp;includePast=true">
                            Show past
                        </a>
                    </c:otherwise>
                </c:choose>
            </div>

            <c:choose>
                <c:when test="${empty windows}">
                    <div class="empty">
                        <p>
                            <c:choose>
                                <c:when test="${includePast}">No maintenance windows found for this resource.</c:when>
                                <c:otherwise>No upcoming maintenance windows scheduled for this resource.</c:otherwise>
                            </c:choose>
                        </p>
                    </div>
                </c:when>
                <c:otherwise>
                    <table class="table">
                        <thead>
                            <tr>
                                <th>Start</th>
                                <th>End</th>
                                <th>Reason</th>
                                <th>Status</th>
                                <th>Created by</th>
                                <th>Actions</th>
                            </tr>
                        </thead>
                        <tbody>
                            <c:forEach var="w" items="${windows}">
                                <tr>
                                    <td class="mono"><c:out value="${lrs:dateTime(w.startAt)}"/></td>
                                    <td class="mono"><c:out value="${lrs:dateTime(w.endAt)}"/></td>
                                    <td><c:out value="${w.reason}"/></td>
                                    <td>
                                        <span class="badge badge-${fn:toLowerCase(w.status)}">
                                            <c:out value="${w.status.label}"/>
                                        </span>
                                    </td>
                                    <td>
                                        <c:choose>
                                            <c:when test="${not empty w.createdByName}">
                                                <c:out value="${w.createdByName}"/>
                                            </c:when>
                                            <c:otherwise><span class="muted">&mdash;</span></c:otherwise>
                                        </c:choose>
                                    </td>
                                    <td class="table-actions">
                                        <c:if test="${w.status == 'SCHEDULED'}">
                                            <form method="post"
                                                  action="${pageContext.request.contextPath}/manage/maintenance/cancel"
                                                  data-confirm="Cancel this maintenance window?">
                                                <t:csrf/>
                                                <input type="hidden" name="id" value="${w.id}">
                                                <input type="hidden" name="resourceId" value="${resource.id}">
                                                <c:if test="${includePast}">
                                                    <input type="hidden" name="includePast" value="true">
                                                </c:if>
                                                <button type="submit" class="btn btn-danger btn-sm">Cancel</button>
                                            </form>
                                        </c:if>
                                    </td>
                                </tr>
                            </c:forEach>
                        </tbody>
                    </table>
                </c:otherwise>
            </c:choose>
        </section>

        <div class="row">
            <a class="btn btn-ghost" href="${pageContext.request.contextPath}/manage/resources">
                Back to manage resources
            </a>
        </div>
    </div>
</t:page>