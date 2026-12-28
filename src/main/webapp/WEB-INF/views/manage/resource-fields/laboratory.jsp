<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- Laboratory fields, included by resource-form.jsp --%>
<t:field name="labNumber" label="Laboratory number" required="true" maxlength="20"/>
<t:field name="supervisor" label="Laboratory supervisor" required="true" maxlength="120"/>
<t:field name="availableWorkstations" label="Available workstations" inputType="number" min="0" required="true"/>
<t:field name="supportedActivities" label="Supported activities" inputType="textarea" required="true" maxlength="2000"/>
