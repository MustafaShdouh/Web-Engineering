<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<t:page title="Manage resources" eyebrow="11 · Manage resources" active="manage-resources">

  <div class="page-head row">
    <h1>Resources</h1>
    <a class="btn btn-primary" href="${ctx}/manage/resources/new">New resource</a>
  </div>

  <form method="get" action="${ctx}/manage/resources" class="toolbar">
    <div class="field">
      <label for="type">Type</label>
      <select id="type" name="type">
        <option value="">All types</option>
        <c:forEach var="t" items="${types}">
          <option value="${t}" ${form.type == t.name() ? 'selected' : ''}><c:out value="${t.label}"/></option>
        </c:forEach>
      </select>
    </div>
    <div class="field">
      <label for="status">Status</label>
      <select id="status" name="status">
        <option value="">All statuses</option>
        <c:forEach var="s" items="${statuses}">
          <option value="${s}" ${form.status == s.name() ? 'selected' : ''}><c:out value="${s.label}"/></option>
        </c:forEach>
      </select>
    </div>
    <div class="field">
      <label for="q">Search</label>
      <input type="search" id="q" name="q" placeholder="Name or location" value="${fn:escapeXml(form.q)}">
    </div>
    <button type="submit" class="btn">Filter</button>
  </form>

  <c:choose>
    <c:when test="${empty page.items}">
      <div class="empty">No resources match these filters.</div>
    </c:when>
    <c:otherwise>
      <div class="table-wrap">
        <table class="table">
          <thead>
            <tr><th></th><th>Name</th><th>Type</th><th>Department</th><th>Location</th><th>Capacity</th><th>Status</th><th>Actions</th></tr>
          </thead>
          <tbody>
            <c:forEach var="r" items="${page.items}">
              <tr>
                <td>
                  <c:choose>
                    <c:when test="${not empty r.imagePath}">
                      <img class="thumb" src="${ctx}/resources/image?id=${r.id}" alt="" loading="lazy">
                    </c:when>
                    <c:otherwise><span class="thumb thumb-empty mono">—</span></c:otherwise>
                  </c:choose>
                </td>
                <td><c:out value="${r.name}"/></td>
                <td><c:out value="${r.type.label}"/></td>
                <td><c:out value="${r.departmentName}"/></td>
                <td><c:out value="${r.location}"/></td>
                <td class="mono"><c:out value="${empty r.capacity ? '—' : r.capacity}"/></td>
                <td><span class="badge badge-${fn:toLowerCase(r.status)}"><c:out value="${r.status.label}"/></span></td>
                <td class="table-actions">
                  <a class="btn btn-sm" href="${ctx}/manage/resources/edit?id=${r.id}">Edit</a>
                  <form method="post" action="${ctx}/manage/resources/status" class="row">
                    <t:csrf/>
                    <input type="hidden" name="id" value="${r.id}">
                    <select name="status" aria-label="New status for ${fn:escapeXml(r.name)}">
                      <option value="AVAILABLE" ${r.status == 'AVAILABLE' ? 'selected' : ''}>Activate</option>
                      <option value="UNAVAILABLE" ${r.status == 'UNAVAILABLE' ? 'selected' : ''}>Mark unavailable</option>
                      <option value="UNDER_MAINTENANCE" ${r.status == 'UNDER_MAINTENANCE' ? 'selected' : ''}>Under maintenance</option>
                      <option value="INACTIVE" ${r.status == 'INACTIVE' ? 'selected' : ''}>Deactivate</option>
                    </select>
                    <button type="submit" class="btn btn-sm">Set</button>
                  </form>
                  <a class="btn btn-sm btn-ghost" href="${ctx}/manage/maintenance?resourceId=${r.id}">Maintenance</a>
                  <a class="btn btn-sm btn-ghost" href="${ctx}/manage/resources/history?id=${r.id}">History</a>
                  <c:if test="${r.requiresTraining}">
                    <a class="btn btn-sm btn-ghost" href="${ctx}/manage/resources/training?id=${r.id}">Training</a>
                  </c:if>
                  <form method="post" action="${ctx}/manage/resources/delete"
                        data-confirm="Delete ${fn:escapeXml(r.name)}? This cannot be undone.">
                    <t:csrf/>
                    <input type="hidden" name="id" value="${r.id}">
                    <button type="submit" class="btn btn-sm btn-danger">Delete</button>
                  </form>
                </td>
              </tr>
            </c:forEach>
          </tbody>
        </table>
      </div>
      <t:pager page="${page}" baseUrl="${pagerBase}"/>
    </c:otherwise>
  </c:choose>
</t:page>
