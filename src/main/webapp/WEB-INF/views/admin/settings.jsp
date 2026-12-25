<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="lrs" uri="http://se432.edu/lrs" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<t:page title="Settings" eyebrow="23 · Settings" active="settings">
  <div class="page-head"><h1>Settings</h1></div>

  <form method="post" action="${ctx}/admin/settings" class="card stack">
    <t:csrf/>
    <t:field name="maxReservationMinutes" label="Maximum reservation length (minutes)" inputType="number"
             required="true" min="15" help="15 to 1440, in steps of 15."/>
    <t:field name="maxDaysAhead" label="How many days ahead users can reserve" inputType="number"
             required="true" min="1" help="1 to 365."/>
    <t:field name="defaultOpenTime" label="Default opening time" inputType="time" required="true"
             help="Used by resources without their own hours."/>
    <t:field name="defaultCloseTime" label="Default closing time" inputType="time" required="true"/>
    <div class="row">
      <button type="submit" class="btn btn-primary">Save settings</button>
      <span class="muted">Last updated: ${lrs:dateTime(settings.updatedAt)}</span>
    </div>
  </form>
</t:page>
