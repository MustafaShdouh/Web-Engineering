<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- Computer workstation fields, included by resource-form.jsp --%>
<t:field name="specifications" label="Computer specifications" inputType="textarea" required="true" maxlength="2000"/>
<t:field name="installedSoftware" label="Installed software" inputType="textarea" required="true" maxlength="2000"/>
<t:field name="operatingSystem" label="Operating system" required="true" maxlength="60"/>
