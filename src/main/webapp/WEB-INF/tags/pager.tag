<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="page" required="true" type="edu.se432.lrs.model.Page" %>
<%@ attribute name="baseUrl" required="true" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%-- Previous / numbered / next links (owner S2). baseUrl keeps its own query, e.g. /my/reservations?tab=history --%>
<c:if test="${page.totalPages > 1}">
  <c:set var="sep" value="${fn:contains(baseUrl, '?') ? '&' : '?'}"/>
  <c:set var="base" value="${pageContext.request.contextPath}${baseUrl}${sep}page="/>
  <nav class="pagination" aria-label="Pages">
    <c:choose>
      <c:when test="${page.hasPrevious}"><a class="btn btn-sm" href="${fn:escapeXml(base)}${page.page - 1}">← Previous</a></c:when>
      <c:otherwise><span class="btn btn-sm disabled" aria-disabled="true">← Previous</span></c:otherwise>
    </c:choose>
    <c:forEach var="n" begin="1" end="${page.totalPages}">
      <c:choose>
        <c:when test="${n == page.page}"><span class="btn btn-sm active" aria-current="page">${n}</span></c:when>
        <c:otherwise><a class="btn btn-sm" href="${fn:escapeXml(base)}${n}">${n}</a></c:otherwise>
      </c:choose>
    </c:forEach>
    <c:choose>
      <c:when test="${page.hasNext}"><a class="btn btn-sm" href="${fn:escapeXml(base)}${page.page + 1}">Next →</a></c:when>
      <c:otherwise><span class="btn btn-sm disabled" aria-disabled="true">Next →</span></c:otherwise>
    </c:choose>
  </nav>
</c:if>
