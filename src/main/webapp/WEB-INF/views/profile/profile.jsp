<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<t:page title="Profile" eyebrow="09 · Profile" active="profile" scripts="register.js">
  <div class="page-head"><h1>Profile</h1></div>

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
    </dl>
  </div>

  <form method="post" action="${ctx}/profile" class="card stack">
    <t:csrf/>
    <h2>Edit profile</h2>
    <t:field name="fullName" label="Full name" required="true" maxlength="120"/>
    <div class="field">
      <label for="facultyId">Faculty <span class="muted">*</span></label>
      <select id="facultyId" name="facultyId" class="${not empty errors.facultyId ? 'is-invalid' : ''}">
        <option value="">Choose…</option>
        <c:forEach var="f" items="${faculties}">
          <option value="${f.id}" ${form.facultyId == f.id.toString() ? 'selected' : ''}><c:out value="${f.name}"/></option>
        </c:forEach>
      </select>
      <c:if test="${not empty errors.facultyId}"><p class="field-error"><c:out value="${errors.facultyId}"/></p></c:if>
    </div>
    <div class="field">
      <label for="departmentId">Department <span class="muted">*</span></label>
      <select id="departmentId" name="departmentId" class="${not empty errors.departmentId ? 'is-invalid' : ''}">
        <option value="">${empty departments ? 'Choose a faculty first' : 'Choose…'}</option>
        <c:forEach var="d" items="${departments}">
          <option value="${d.id}" ${form.departmentId == d.id.toString() ? 'selected' : ''}><c:out value="${d.name}"/></option>
        </c:forEach>
      </select>
      <c:if test="${not empty errors.departmentId}"><p class="field-error"><c:out value="${errors.departmentId}"/></p></c:if>
    </div>
    <div class="row"><button type="submit" class="btn btn-primary">Save profile</button></div>
  </form>

  <form method="post" action="${ctx}/profile/password" class="card stack">
    <t:csrf/>
    <h2>Change password</h2>
    <t:field name="currentPassword" label="Current password" inputType="password" required="true"/>
    <t:field name="newPassword" label="New password" inputType="password" required="true" maxlength="72"
             help="8 to 72 characters with at least one letter and one digit."/>
    <t:field name="confirmPassword" label="Confirm new password" inputType="password" required="true" maxlength="72"/>
    <div class="row"><button type="submit" class="btn btn-primary">Change password</button></div>
  </form>
</t:page>
