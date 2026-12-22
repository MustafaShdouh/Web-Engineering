<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%-- Scientific equipment fields, included by resource-form.jsp --%>
<t:field name="model" label="Equipment model" required="true" maxlength="80"/>
<t:field name="serialNumber" label="Equipment serial number" required="true" maxlength="80"/>
<t:field name="usageInstructions" label="Usage instructions" inputType="textarea" required="true" maxlength="4000"/>
<div class="field">
  <label class="row"><input type="checkbox" name="requiresTraining" ${form.requiresTraining == 'on' ? 'checked' : ''}> Requires training / authorization</label>
</div>
<t:field name="trainingNotes" label="Training notes" inputType="textarea" maxlength="2000"/>
