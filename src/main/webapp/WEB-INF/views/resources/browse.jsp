<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>

<t:page title="Resources" eyebrow="01 · Resources" active="resources" scripts="browse.js">
    <div class="stack">
        <form id="search-form" class="card toolbar stack" method="get"
              action="${pageContext.request.contextPath}/resources">
            <div class="form-grid">
                <div class="field">
                    <label for="f-name">Name</label>
                    <input id="f-name" name="name" type="text"
                           value="${fn:escapeXml(form['name'])}"
                           placeholder="Search by name"
                           class="${not empty errors['name'] ? 'is-invalid' : ''}">
                    <c:if test="${not empty errors['name']}">
                        <span class="field-error"><c:out value="${errors['name']}"/></span>
                    </c:if>
                </div>

                <div class="field">
                    <label for="f-type">Type</label>
                    <select id="f-type" name="type"
                            class="${not empty errors['type'] ? 'is-invalid' : ''}">
                        <option value="">All types</option>
                        <c:forEach var="rt" items="${types}">
                            <option value="${rt}" ${form['type'] == rt.name() ? 'selected' : ''}>
                                <c:out value="${rt.label}"/>
                            </option>
                        </c:forEach>
                    </select>
                    <c:if test="${not empty errors['type']}">
                        <span class="field-error"><c:out value="${errors['type']}"/></span>
                    </c:if>
                </div>

                <div class="field">
                    <label for="f-faculty">Faculty</label>
                    <select id="f-faculty" name="facultyId"
                            class="${not empty errors['facultyId'] ? 'is-invalid' : ''}">
                        <option value="">All faculties</option>
                        <c:forEach var="fac" items="${faculties}">
                            <option value="${fac.id}" ${form['facultyId'] == fac.id.toString() ? 'selected' : ''}>
                                <c:out value="${fac.name}"/>
                            </option>
                        </c:forEach>
                    </select>
                    <c:if test="${not empty errors['facultyId']}">
                        <span class="field-error"><c:out value="${errors['facultyId']}"/></span>
                    </c:if>
                </div>

                <div class="field">
                    <label for="f-department">Department</label>
                    <select id="f-department" name="departmentId"
                            data-selected-dept="${fn:escapeXml(form['departmentId'])}"
                            class="${not empty errors['departmentId'] ? 'is-invalid' : ''}">
                        <option value="">All departments</option>
                        <c:forEach var="dept" items="${departments}">
                            <option value="${dept.id}" ${form['departmentId'] == dept.id.toString() ? 'selected' : ''}>
                                <c:out value="${dept.name}"/>
                            </option>
                        </c:forEach>
                    </select>
                    <c:if test="${not empty errors['departmentId']}">
                        <span class="field-error"><c:out value="${errors['departmentId']}"/></span>
                    </c:if>
                </div>

                <div class="field">
                    <label for="f-location">Location</label>
                    <input id="f-location" name="location" type="text"
                           value="${fn:escapeXml(form['location'])}"
                           placeholder="Building or room"
                           class="${not empty errors['location'] ? 'is-invalid' : ''}">
                    <c:if test="${not empty errors['location']}">
                        <span class="field-error"><c:out value="${errors['location']}"/></span>
                    </c:if>
                </div>

                <div class="field">
                    <label for="f-status">Status</label>
                    <select id="f-status" name="status"
                            class="${not empty errors['status'] ? 'is-invalid' : ''}">
                        <option value="">All statuses</option>
                        <c:forEach var="st" items="${statuses}">
                            <option value="${st}" ${form['status'] == st.name() ? 'selected' : ''}>
                                <c:out value="${st.label}"/>
                            </option>
                        </c:forEach>
                    </select>
                    <c:if test="${not empty errors['status']}">
                        <span class="field-error"><c:out value="${errors['status']}"/></span>
                    </c:if>
                </div>

                <div class="field">
                    <label for="f-date">Date</label>
                    <input id="f-date" name="date" type="date"
                           value="${fn:escapeXml(form['date'])}"
                           class="${not empty errors['date'] ? 'is-invalid' : ''}">
                    <c:if test="${not empty errors['date']}">
                        <span class="field-error"><c:out value="${errors['date']}"/></span>
                    </c:if>
                </div>

                <div class="field">
                    <label for="f-start">Start time</label>
                    <input id="f-start" name="startTime" type="time" step="900"
                           value="${fn:escapeXml(form['startTime'])}"
                           class="${not empty errors['startTime'] ? 'is-invalid' : ''}">
                    <c:if test="${not empty errors['startTime']}">
                        <span class="field-error"><c:out value="${errors['startTime']}"/></span>
                    </c:if>
                </div>

                <div class="field">
                    <label for="f-end">End time</label>
                    <input id="f-end" name="endTime" type="time" step="900"
                           value="${fn:escapeXml(form['endTime'])}"
                           class="${not empty errors['endTime'] ? 'is-invalid' : ''}">
                    <c:if test="${not empty errors['endTime']}">
                        <span class="field-error"><c:out value="${errors['endTime']}"/></span>
                    </c:if>
                </div>

                <div class="field">
                    <label for="f-capacity">Min capacity</label>
                    <input id="f-capacity" name="minCapacity" type="number" min="0"
                           value="${fn:escapeXml(form['minCapacity'])}"
                           placeholder="Any"
                           class="${not empty errors['minCapacity'] ? 'is-invalid' : ''}">
                    <c:if test="${not empty errors['minCapacity']}">
                        <span class="field-error"><c:out value="${errors['minCapacity']}"/></span>
                    </c:if>
                </div>

                <div class="field">
                    <label for="f-specs">Specifications</label>
                    <input id="f-specs" name="specs" type="text"
                           value="${fn:escapeXml(form['specs'])}"
                           placeholder="Software, GPU, model..."
                           class="${not empty errors['specs'] ? 'is-invalid' : ''}">
                    <c:if test="${not empty errors['specs']}">
                        <span class="field-error"><c:out value="${errors['specs']}"/></span>
                    </c:if>
                </div>
            </div>

            <p class="help">Date, start time, and end time work together: fill all three or leave all three empty.</p>

            <div class="row">
                <button type="submit" class="btn btn-primary">Search</button>
                <a class="btn btn-ghost" href="${pageContext.request.contextPath}/resources">Clear filters</a>
            </div>
        </form>

        <div id="results-region" class="stack">
            <p id="results-error" class="alert alert-error" hidden></p>

            <p id="results-count" class="muted mono">
                <c:out value="${page.total}"/> resource(s) found
            </p>

            <div id="results-body">
                <c:choose>
                    <c:when test="${empty page.items}">
                        <div class="empty stack">
                            <p>No resources match your current filters.</p>
                            <a class="btn btn-ghost" href="${pageContext.request.contextPath}/resources">Clear filters</a>
                        </div>
                    </c:when>
                    <c:otherwise>
                        <div class="card-grid" id="results-grid">
                            <c:forEach var="r" items="${page.items}">
                                <a class="card card-link stack"
                                   href="${pageContext.request.contextPath}/resources/view?id=${r.id}">
                                    <c:choose>
                                        <c:when test="${not empty r.imagePath}">
                                            <img src="${pageContext.request.contextPath}/resources/image?id=${r.id}"
                                                 alt="${fn:escapeXml(r.name)}">
                                        </c:when>
                                        <c:otherwise>
                                            <div class="mono muted">
                                                <c:choose>
                                                    <c:when test="${r.type == 'LABORATORY'}">LB</c:when>
                                                    <c:when test="${r.type == 'COMPUTER_WORKSTATION'}">CW</c:when>
                                                    <c:when test="${r.type == 'SCIENTIFIC_EQUIPMENT'}">SE</c:when>
                                                    <c:otherwise>MR</c:otherwise>
                                                </c:choose>
                                            </div>
                                        </c:otherwise>
                                    </c:choose>

                                    <div class="stack">
                                        <h2><c:out value="${r.name}"/></h2>
                                        <p class="muted">
                                            <c:out value="${r.type.label}"/>
                                            <c:if test="${not empty r.categoryName}">
                                                &middot; <c:out value="${r.categoryName}"/>
                                            </c:if>
                                        </p>
                                        <p class="muted">
                                            <c:out value="${r.departmentName}"/> &middot; <c:out value="${r.location}"/>
                                        </p>
                                        <c:if test="${not empty r.capacity}">
                                            <p class="muted mono">Capacity: <c:out value="${r.capacity}"/></p>
                                        </c:if>
                                    </div>

                                    <div class="row">
                                        <span class="badge badge-${fn:toLowerCase(r.status)}">
                                            <c:out value="${r.status.label}"/>
                                        </span>
                                        <c:if test="${r.requiresTraining}">
                                            <span class="badge badge-pending">Training required</span>
                                        </c:if>
                                    </div>
                                </a>
                            </c:forEach>
                        </div>
                    </c:otherwise>
                </c:choose>
            </div>

            <div id="results-pager">
                <c:if test="${not empty page.items}">
                    <t:pager page="${page}" baseUrl="${baseUrl}"/>
                </c:if>
            </div>
        </div>
    </div>
</t:page>