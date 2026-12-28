<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%-- Hidden CSRF token (owner S1). Put <t:csrf/> as the first element of every POST form. --%>
<input type="hidden" name="_csrf" value="${sessionScope.csrfToken}">
