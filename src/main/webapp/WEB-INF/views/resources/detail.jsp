<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="lrs" uri="http://se432.edu/lrs" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>

<t:page title="${resource.name}" eyebrow="02 · Resource" active="resources">
    <div class="stack">
        <div class="row">
            <span class="badge badge-${fn:toLowerCase(resource.status)}">
                <c:out value="${resource.status.label}"/>
            </span>
            <c:if test="${resource.requiresTraining}">
                <span class="badge badge-pending">Training required</span>
            </c:if>
        </div>

        <div class="row">
            <c:choose>
                <c:when test="${canReserve}">
                    <a class="btn btn-primary"
                       href="${pageContext.request.contextPath}/my/reservations/new?resourceId=${resource.id}">
                        Reserve
                    </a>
                </c:when>
                <c:when test="${not empty reserveBlockedReason}">
                    <p class="muted"><c:out value="${reserveBlockedReason}"/></p>
                </c:when>
            </c:choose>

            <c:if test="${canManage}">
                <a class="btn btn-sm"
                   href="${pageContext.request.contextPath}/manage/resources/edit?id=${resource.id}">
                    Edit
                </a>
                <a class="btn btn-sm"
                   href="${pageContext.request.contextPath}/manage/maintenance?resourceId=${resource.id}">
                    Maintenance
                </a>
                <a class="btn btn-sm"
                   href="${pageContext.request.contextPath}/manage/resources/history?id=${resource.id}">
                    History
                </a>
                <a class="btn btn-sm"
                   href="${pageContext.request.contextPath}/manage/resources/training?id=${resource.id}">
                    Training
                </a>
            </c:if>
        </div>

        <c:if test="${not empty resource.imagePath}">
            <div class="card">
                <img src="${pageContext.request.contextPath}/resources/image?id=${resource.id}"
                     alt="${fn:escapeXml(resource.name)}">
            </div>
        </c:if>

        <section class="card stack">
            <h2>Details</h2>
            <dl class="kv">
                <dt>Name</dt>
                <dd><c:out value="${resource.name}"/></dd>

                <dt>Description</dt>
                <dd>
                    <c:choose>
                        <c:when test="${not empty resource.description}">
                            <c:out value="${resource.description}"/>
                        </c:when>
                        <c:otherwise><span class="muted">—</span></c:otherwise>
                    </c:choose>
                </dd>

                <dt>Type</dt>
                <dd><c:out value="${resource.type.label}"/></dd>

                <dt>Category</dt>
                <dd>
                    <c:choose>
                        <c:when test="${not empty resource.categoryName}">
                            <c:out value="${resource.categoryName}"/>
                        </c:when>
                        <c:otherwise><span class="muted">—</span></c:otherwise>
                    </c:choose>
                </dd>

                <dt>Faculty</dt>
                <dd><c:out value="${resource.facultyName}"/></dd>

                <dt>Department</dt>
                <dd><c:out value="${resource.departmentName}"/></dd>

                <dt>Location</dt>
                <dd><c:out value="${resource.location}"/></dd>

                <dt>Capacity</dt>
                <dd>
                    <c:choose>
                        <c:when test="${not empty resource.capacity}">
                            <c:out value="${resource.capacity}"/>
                        </c:when>
                        <c:otherwise><span class="muted">—</span></c:otherwise>
                    </c:choose>
                </dd>

                <dt>Status</dt>
                <dd>
                    <span class="badge badge-${fn:toLowerCase(resource.status)}">
                        <c:out value="${resource.status.label}"/>
                    </span>
                </dd>

                <dt>Operating hours</dt>
                <dd class="mono">
                    <c:out value="${lrs:time(openTime)}"/> &ndash; <c:out value="${lrs:time(closeTime)}"/>
                    <c:if test="${empty resource.openTime}">
                        <span class="muted">(default)</span>
                    </c:if>
                </dd>

                <dt>Open to all</dt>
                <dd><c:out value="${resource.openToAll ? 'Yes' : 'No'}"/></dd>
            </dl>
        </section>

        <c:if test="${not empty resource.specificAttributes}">
            <section class="card stack">
                <h2><c:out value="${resource.type.label}"/> attributes</h2>
                <dl class="kv">
                    <c:forEach var="entry" items="${resource.specificAttributes}">
                        <dt><c:out value="${entry.key}"/></dt>
                        <dd><c:out value="${entry.value}"/></dd>
                    </c:forEach>
                </dl>
            </section>
        </c:if>

        <section class="card stack">
            <h2>Availability calendar</h2>
            <div class="calendar"
                 data-resource-id="${resource.id}"
                 data-days="7"
                 data-select="false"></div>
        </section>

        <div class="row">
            <a class="btn btn-ghost" href="${pageContext.request.contextPath}/resources">
                Back to resources
            </a>
        </div>
    </div>
</t:page>