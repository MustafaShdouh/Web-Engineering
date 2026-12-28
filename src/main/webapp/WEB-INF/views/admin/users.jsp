<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="lrs" uri="http://se432.edu/lrs" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<t:page title="Users" eyebrow="20 · Users" active="users">
  <div class="page-head"><h1>Users</h1></div>

  <form method="get" action="${ctx}/admin/users" class="toolbar">
    <div class="field">
      <label for="q">Search</label>
      <input type="search" id="q" name="q" placeholder="Name, email or university ID" value="${fn:escapeXml(form.q)}">
    </div>
    <div class="field">
      <label for="role">Role</label>
      <select id="role" name="role">
        <option value="">All roles</option>
        <c:forEach var="r" items="${roles}">
          <option value="${r}" ${form.role == r.name() ? 'selected' : ''}><c:out value="${r.label}"/></option>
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
    <button type="submit" class="btn">Filter</button>
  </form>

  <c:choose>
    <c:when test="${empty page.items}">
      <div class="empty">No users match these filters.</div>
    </c:when>
    <c:otherwise>
      <div class="table-wrap">
        <table class="table">
          <thead>
            <tr><th>Name</th><th>Email</th><th>University ID</th><th>Faculty / department</th><th>Role</th><th>Status</th><th>Created</th></tr>
          </thead>
          <tbody>
            <c:forEach var="u" items="${page.items}">
              <tr>
                <td><a href="${ctx}/admin/users/view?id=${u.id}"><c:out value="${u.fullName}"/></a></td>
                <td class="mono"><c:out value="${u.email}"/></td>
                <td class="mono"><c:out value="${u.universityId}"/></td>
                <td><c:out value="${u.facultyName}"/> / <c:out value="${u.departmentName}"/></td>
                <td><span class="badge badge-role"><c:out value="${u.role.label}"/></span></td>
                <td><span class="badge badge-${fn:toLowerCase(u.status)}"><c:out value="${u.status.label}"/></span></td>
                <td class="mono">${lrs:date(u.createdAt)}</td>
              </tr>
            </c:forEach>
          </tbody>
        </table>
      </div>
      <t:pager page="${page}" baseUrl="${pagerBase}"/>
    </c:otherwise>
  </c:choose>
</t:page>
