<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- Meeting room fields, included by resource-form.jsp --%>
<t:field name="roomNumber" label="Room number" required="true" maxlength="20"/>
<t:field name="seatingCapacity" label="Seating capacity" inputType="number" min="1" required="true"/>
<t:field name="facilities" label="Available facilities" inputType="textarea" required="true" maxlength="2000"/>
