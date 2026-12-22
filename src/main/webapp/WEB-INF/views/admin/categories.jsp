<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%@ taglib prefix="lrs" uri="http://se432.edu/lrs" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<t:page title="Categories" eyebrow="22 · Categories" active="categories">

  <div class="page-head"><h1>Categories</h1></div>

  <form method="post" action="${ctx}/admin/categories" class="card toolbar">
    <t:csrf/>
    <div class="field">
      <label for="type">Type</label>
      <select id="type" name="type" required class="${not empty errors.type ? 'is-invalid' : ''}">
        <option value="">Choose…</option>
        <c:forEach var="t" items="${types}">
          <option value="${t}" ${form.type == t.name() ? 'selected' : ''}><c:out value="${t.label}"/></option>
        </c:forEach>
      </select>
      <c:if test="${not empty errors.type}"><p class="field-error"><c:out value="${errors.type}"/></p></c:if>
    </div>
    <t:field name="name" label="New category name" required="true" maxlength="80"/>
    <button type="submit" class="btn btn-primary">Add category</button>
  </form>

  <c:forEach var="entry" items="${byType}">
    <h2><c:out value="${entry.key.label}"/></h2>
    <c:choose>
      <c:when test="${empty entry.value}">
        <div class="empty">No categories for this type.</div>
      </c:when>
      <c:otherwise>
        <div class="table-wrap">
          <table class="table">
            <thead><tr><th>Name</th><th>Actions</th></tr></thead>
            <tbody>
              <c:forEach var="cat" items="${entry.value}">
                <tr>
                  <td>
                    <form method="post" action="${ctx}/admin/categories/update" class="row">
                      <t:csrf/>
                      <input type="hidden" name="id" value="${cat.id}">
                      <input type="text" name="name" value="${fn:escapeXml(cat.name)}" required maxlength="80"
                             aria-label="Name of category ${fn:escapeXml(cat.name)}">
                      <button type="submit" class="btn btn-sm">Rename</button>
                    </form>
                  </td>
                  <td class="table-actions">
                    <form method="post" action="${ctx}/admin/categories/delete"
                          data-confirm="Delete the category ${fn:escapeXml(cat.name)}? Its resources keep no category.">
                      <t:csrf/>
                      <input type="hidden" name="id" value="${cat.id}">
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
  </c:forEach>
</t:page>
