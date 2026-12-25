<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<t:page title="Faculties" eyebrow="21 · Faculties & departments" active="orgs">
  <div class="page-head">
    <h1>Faculties</h1>
    <a class="btn" href="${ctx}/admin/departments">Departments ↗</a>
  </div>

  <form method="post" action="${ctx}/admin/faculties" class="card toolbar">
    <t:csrf/>
    <t:field name="name" label="New faculty name" required="true" maxlength="120"/>
    <button type="submit" class="btn btn-primary">Add faculty</button>
  </form>

  <c:choose>
    <c:when test="${empty faculties}">
      <div class="empty">No faculties yet.</div>
    </c:when>
    <c:otherwise>
      <div class="table-wrap">
        <table class="table">
          <thead><tr><th>Name</th><th>Actions</th></tr></thead>
          <tbody>
            <c:forEach var="f" items="${faculties}">
              <tr>
                <td>
                  <form method="post" action="${ctx}/admin/faculties/update" class="row">
                    <t:csrf/>
                    <input type="hidden" name="id" value="${f.id}">
                    <input type="text" name="name" value="${fn:escapeXml(f.name)}" required maxlength="120"
                           aria-label="Name of faculty ${fn:escapeXml(f.name)}">
                    <button type="submit" class="btn btn-sm">Rename</button>
                  </form>
                </td>
                <td class="table-actions">
                  <form method="post" action="${ctx}/admin/faculties/delete"
                        data-confirm="Delete the faculty ${fn:escapeXml(f.name)}?">
                    <t:csrf/>
                    <input type="hidden" name="id" value="${f.id}">
                    <button type="submit" class="btn btn-sm btn-danger">Delete</button>
                  </form>
                </td>
              </tr>
            </c:forEach>
          </tbody>
        </table>
      </div>
    </c:otherwise>
  </c:choose>
</t:page>
