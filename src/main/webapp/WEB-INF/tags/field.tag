<%@ tag pageEncoding="UTF-8" trimDirectiveWhitespaces="true" %>
<%@ attribute name="name" required="true" %>
<%@ attribute name="label" required="true" %>
<%@ attribute name="inputType" required="false" %>
<%@ attribute name="required" required="false" type="java.lang.Boolean" %>
<%@ attribute name="maxlength" required="false" %>
<%@ attribute name="min" required="false" %>
<%@ attribute name="help" required="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%-- One labelled form field (owner S2). Refills from request "form" and shows request "errors" under it.
     inputType: text (default), number, time, date, email, textarea.
     Attributes are read through pageScope so they never mix with request attributes of the same name. --%>
<c:set var="value" value="${requestScope.form[pageScope.name]}"/>
<c:set var="err" value="${requestScope.errors[pageScope.name]}"/>
<div class="field">
  <label for="${pageScope.name}"><c:out value="${pageScope.label}"/><c:if test="${pageScope.required}"><span class="muted"> *</span></c:if></label>
  <c:choose>
    <c:when test="${pageScope.inputType == 'textarea'}">
      <textarea id="${pageScope.name}" name="${pageScope.name}" rows="3" ${pageScope.required ? ' required ' : ''}
                ${not empty pageScope.maxlength ? ' maxlength="'.concat(pageScope.maxlength).concat('" ') : ''}
                class="${not empty pageScope.err ? 'is-invalid' : ''}"><c:out value="${pageScope.value}"/></textarea>
    </c:when>
    <c:otherwise>
      <input id="${pageScope.name}" name="${pageScope.name}" type="${empty pageScope.inputType ? 'text' : pageScope.inputType}" value="${fn:escapeXml(pageScope.value)}"
             ${pageScope.required ? ' required ' : ''}
             ${not empty pageScope.maxlength ? ' maxlength="'.concat(pageScope.maxlength).concat('" ') : ''}
             ${not empty pageScope.min ? ' min="'.concat(pageScope.min).concat('" ') : ''}
             class="${not empty pageScope.err ? 'is-invalid' : ''}">
    </c:otherwise>
  </c:choose>
  <c:if test="${not empty pageScope.help}"><p class="help"><c:out value="${pageScope.help}"/></p></c:if>
  <c:if test="${not empty pageScope.err}"><p class="field-error"><c:out value="${pageScope.err}"/></p></c:if>
</div>
