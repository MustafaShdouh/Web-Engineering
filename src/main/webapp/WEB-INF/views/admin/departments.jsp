<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<t:page title="Departments" eyebrow="21 · Faculties & departments" active="orgs">
  <div class="page-head">
    <h1>Departments</h1>
    <a class="btn btn-ghost" href="${ctx}/admin/faculties">← Faculties</a>
  </div>

  <form method="post" action="${ctx}/admin/departments" class="card toolbar">
    <t:csrf/>
    <div class="field">
      <label for="facultyId">Faculty</label>
      <select id="facultyId" name="facultyId" required class="${not empty errors.facultyId ? 'is-invalid' : ''}">
        <option value="">Choose…</option>
        <c:forEach var="f" items="${faculties}">
          <option value="${f.id}" ${form.facultyId == f.id.toString() ? 'selected' : ''}><c:out value="${f.name}"/></option>
        </c:forEach>
      </select>
      <c:if test="${not empty errors.facultyId}"><p class="field-error"><c:out value="${errors.facultyId}"/></p></c:if>
    </div>
    <t:field name="name" label="New department name" required="true" maxlength="120"/>
    <button type="submit" class="btn btn-primary">Add department</button>
  </form>

  <c:if test="${empty byFaculty}"><div class="empty">No departments yet.</div></c:if>
  <c:forEach var="entry" items="${byFaculty}">
    <h2><c:out value="${entry.key}"/></h2>
    <div class="table-wrap">
      <table class="table">
        <thead><tr><th>Faculty and name</th><th>Actions</th></tr></thead>
        <tbody>
          <c:forEach var="d" items="${entry.value}">
            <tr>
              <td>
                <form method="post" action="${ctx}/admin/departments/update" class="row">
                  <t:csrf/>
                  <input type="hidden" name="id" value="${d.id}">
                  <select name="facultyId" aria-label="Faculty of ${fn:escapeXml(d.name)}">
                    <c:forEach var="f" items="${faculties}">
                      <option value="${f.id}" ${f.id == d.facultyId ? 'selected' : ''}><c:out value="${f.name}"/></option>
                    </c:forEach>
                  </select>
                  <input type="text" name="name" value="${fn:escapeXml(d.name)}" required maxlength="120"
                         aria-label="Name of department ${fn:escapeXml(d.name)}">
                  <button type="submit" class="btn btn-sm">Save</button>
                </form>
              </td>
              <td class="table-actions">
                <form method="post" action="${ctx}/admin/departments/delete"
                      data-confirm="Delete the department ${fn:escapeXml(d.name)}?">
                  <t:csrf/>
                  <input type="hidden" name="id" value="${d.id}">
                  <button type="submit" class="btn btn-sm btn-danger">Delete</button>
                </form>
              </td>
            </tr>
          </c:forEach>
        </tbody>
      </table>
    </div>
  </c:forEach>
</t:page>
