<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="lrs" uri="http://se432.edu/lrs" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<t:page title="User" eyebrow="20 · Users" active="users" scripts="admin-users.js">
  <div class="page-head">
    <h1><c:out value="${user.fullName}"/></h1>
    <a class="btn btn-ghost" href="${ctx}/admin/users">← Back to users</a>
  </div>

  <div class="card">
    <dl class="kv">
      <dt>Full name</dt><dd><c:out value="${user.fullName}"/></dd>
      <dt>Email</dt><dd><c:out value="${user.email}"/></dd>
      <dt>University ID</dt><dd><c:out value="${user.universityId}"/></dd>
      <dt>Faculty</dt><dd><c:out value="${user.facultyName}"/></dd>
      <dt>Department</dt><dd><c:out value="${user.departmentName}"/></dd>
      <dt>Role</dt><dd><span class="badge badge-role"><c:out value="${user.role.label}"/></span></dd>
      <c:if test="${user.role == 'LAB_ADMIN'}">
        <dt>Managed department</dt><dd><c:out value="${user.managedDepartmentName}"/></dd>
      </c:if>
      <dt>Status</dt><dd><span class="badge badge-${fn:toLowerCase(user.status)}"><c:out value="${user.status.label}"/></span></dd>
      <dt>Created</dt><dd>${lrs:dateTime(user.createdAt)}</dd>
    </dl>
  </div>

  <div class="card-grid">
    <c:choose>
      <c:when test="${user.status == 'ACTIVE'}">
        <form method="post" action="${ctx}/admin/users/block" class="card stack">
          <t:csrf/>
          <h2>Block</h2>
          <p class="muted">The user is logged out at once and cannot log in again.</p>
          <input type="hidden" name="id" value="${user.id}">
          <div class="row"><button type="submit" class="btn btn-danger">Block user</button></div>
        </form>
      </c:when>
      <c:otherwise>
        <form method="post" action="${ctx}/admin/users/unblock" class="card stack">
          <t:csrf/>
          <h2>Unblock</h2>
          <p class="muted">The user can log in again.</p>
          <input type="hidden" name="id" value="${user.id}">
          <div class="row"><button type="submit" class="btn">Unblock user</button></div>
        </form>
      </c:otherwise>
    </c:choose>

    <form method="post" action="${ctx}/admin/users/role" class="card stack" id="role-form">
      <t:csrf/>
      <h2>Change role</h2>
      <input type="hidden" name="id" value="${user.id}">
      <div class="field">
        <label for="role">Role</label>
        <select id="role" name="role" class="${not empty errors.role ? 'is-invalid' : ''}">
          <c:forEach var="r" items="${roles}">
            <option value="${r}" ${form.role == r.name() ? 'selected' : ''}><c:out value="${r.label}"/></option>
          </c:forEach>
        </select>
        <c:if test="${not empty errors.role}"><p class="field-error"><c:out value="${errors.role}"/></p></c:if>
      </div>
      <div class="field" id="managed-department">
        <label for="managedDepartmentId">Managed department (laboratory administrator only)</label>
        <select id="managedDepartmentId" name="managedDepartmentId" class="${not empty errors.managedDepartmentId ? 'is-invalid' : ''}">
          <option value="">Choose…</option>
          <c:forEach var="d" items="${departments}">
            <option value="${d.id}" ${form.managedDepartmentId == d.id.toString() ? 'selected' : ''}><c:out value="${d.facultyName}"/> / <c:out value="${d.name}"/></option>
          </c:forEach>
        </select>
        <c:if test="${not empty errors.managedDepartmentId}"><p class="field-error"><c:out value="${errors.managedDepartmentId}"/></p></c:if>
      </div>
      <div class="row"><button type="submit" class="btn btn-primary">Update role</button></div>
    </form>

    <form method="post" action="${ctx}/admin/users/delete" class="card stack"
          data-confirm="Delete this user and all their reservations?">
      <t:csrf/>
      <h2>Delete</h2>
      <p class="muted">Removes the account and all its reservations. This cannot be undone.</p>
      <input type="hidden" name="id" value="${user.id}">
      <div class="row"><button type="submit" class="btn btn-danger">Delete user</button></div>
    </form>
  </div>
</t:page>
