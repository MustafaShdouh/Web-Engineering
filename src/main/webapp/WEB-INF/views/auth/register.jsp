<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<%-- Without JavaScript the department list appears after the first submit (the server fills it). --%>
<t:page title="Register" eyebrow="00 · Register" narrow="true" scripts="register.js">
  <div class="page-head"><h1>Create an account</h1></div>

  <form method="post" action="${ctx}/register" class="card stack">
    <t:csrf/>
    <t:field name="fullName" label="Full name" required="true" maxlength="120"/>
    <t:field name="email" label="University email" inputType="email" required="true" maxlength="160"/>
    <t:field name="universityId" label="University ID" required="true" maxlength="20"/>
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
    <fieldset class="field">
      <legend>Account type</legend>
      <label class="row"><input type="radio" name="accountType" value="STUDENT" ${form.accountType == 'FACULTY' ? '' : 'checked'}> Student</label>
      <label class="row"><input type="radio" name="accountType" value="FACULTY" ${form.accountType == 'FACULTY' ? 'checked' : ''}> Faculty member</label>
      <c:if test="${not empty errors.accountType}"><p class="field-error"><c:out value="${errors.accountType}"/></p></c:if>
    </fieldset>
    <t:field name="password" label="Password" inputType="password" required="true" maxlength="72"
             help="8 to 72 characters with at least one letter and one digit."/>
    <t:field name="confirmPassword" label="Confirm password" inputType="password" required="true" maxlength="72"/>
    <button type="submit" class="btn btn-primary">Create account</button>
  </form>

  <p class="muted">Already registered? <a href="${ctx}/login">Log in</a></p>
</t:page>
