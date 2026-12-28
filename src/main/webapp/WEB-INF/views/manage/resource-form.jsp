<%@ page contentType="text/html;charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="t" tagdir="/WEB-INF/tags" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="ctx" value="${pageContext.request.contextPath}"/>
<c:set var="editing" value="${not empty resource}"/>
<c:set var="heading" value="${editing ? 'Edit resource' : 'New resource'}"/>
<t:page title="${heading}" eyebrow="11 · Manage resources" active="manage-resources" scripts="resource-form.js">

  <div class="page-head">
    <h1><c:out value="${heading}"/><c:if test="${not empty type}"> <span class="muted">· <c:out value="${type.label}"/></span></c:if></h1>
  </div>

  <c:choose>
    <%-- Step 1: choose the type --%>
    <c:when test="${empty type}">
      <div class="card-grid">
        <c:forEach var="t" items="${types}" varStatus="st">
          <a class="card card-link" href="${ctx}/manage/resources/new?type=${t}">
            <span class="mono muted">0${st.index + 1}</span>
            <strong><c:out value="${t.label}"/></strong>
            <span class="muted">Create a new <c:out value="${fn:toLowerCase(t.label)}"/> ↗</span>
          </a>
        </c:forEach>
      </div>
    </c:when>

    <%-- Step 2: the form for that type (common fieldset + this type's fieldset only) --%>
    <c:otherwise>
      <c:set var="action" value="${editing ? ctx.concat('/manage/resources/edit?id=').concat(resource.id) : ctx.concat('/manage/resources/new?type=').concat(type)}"/>
      <form method="post" action="${action}" enctype="multipart/form-data" class="card stack" id="resource-form" novalidate>
        <t:csrf/>
        <input type="hidden" name="type" value="${type}">

        <fieldset class="form-grid">
          <legend>Common details</legend>
          <t:field name="name" label="Name" required="true" maxlength="120"/>
          <div class="field">
            <label for="departmentId">Department <span class="muted">*</span></label>
            <select id="departmentId" name="departmentId" required class="${not empty errors.departmentId ? 'is-invalid' : ''}">
              <c:if test="${fn:length(departments) > 1}"><option value="">Choose…</option></c:if>
              <c:forEach var="d" items="${departments}">
                <option value="${d.id}" ${form.departmentId == d.id.toString() ? 'selected' : ''}>
                  <c:out value="${d.facultyName}"/> · <c:out value="${d.name}"/>
                </option>
              </c:forEach>
            </select>
            <p class="help">The faculty is taken from the department.</p>
            <c:if test="${not empty errors.departmentId}"><p class="field-error"><c:out value="${errors.departmentId}"/></p></c:if>
          </div>
          <div class="field">
            <label for="categoryId">Category</label>
            <select id="categoryId" name="categoryId" class="${not empty errors.categoryId ? 'is-invalid' : ''}">
              <option value="">None</option>
              <c:forEach var="cat" items="${categories}">
                <option value="${cat.id}" ${form.categoryId == cat.id.toString() ? 'selected' : ''}><c:out value="${cat.name}"/></option>
              </c:forEach>
            </select>
            <c:if test="${not empty errors.categoryId}"><p class="field-error"><c:out value="${errors.categoryId}"/></p></c:if>
          </div>
          <t:field name="location" label="Location" required="true" maxlength="160"/>
          <t:field name="capacity" label="Capacity" inputType="number" min="1"
                   required="${type == 'LABORATORY'}"
                   help="${type == 'MEETING_ROOM' ? 'Leave empty to use the seating capacity.' : (type == 'LABORATORY' ? '' : 'Optional.')}"/>
          <t:field name="openTime" label="Opens at" inputType="time" help="Leave both times empty to use the default hours."/>
          <t:field name="closeTime" label="Closes at" inputType="time"/>
          <t:field name="description" label="Description" inputType="textarea" maxlength="2000"/>
          <div class="field">
            <label class="row"><input type="checkbox" name="openToAll" ${form.openToAll == 'on' ? 'checked' : ''}> Open to students of every faculty</label>
          </div>
          <div class="field">
            <label for="image">Image</label>
            <input type="file" id="image" name="image" accept="image/png,image/jpeg"
                   class="${not empty errors.image ? 'is-invalid' : ''}">
            <p class="help">JPEG or PNG, 5 MB at most.<c:if test="${editing and not empty resource.imagePath}"> Choosing a file replaces the current image.</c:if></p>
            <c:if test="${not empty errors.image}"><p class="field-error"><c:out value="${errors.image}"/></p></c:if>
            <img id="image-preview" class="preview" alt=""
                 src="${editing and not empty resource.imagePath ? ctx.concat('/resources/image?id=').concat(resource.id) : ''}"
                 ${editing and not empty resource.imagePath ? '' : 'hidden'}>
          </div>
        </fieldset>

        <fieldset class="form-grid">
          <legend><c:out value="${type.label}"/> details</legend>
          <jsp:include page="resource-fields/${fn:toLowerCase(type)}.jsp"/>
        </fieldset>

        <div class="row">
          <button type="submit" class="btn btn-primary"><c:out value="${editing ? 'Save changes' : 'Create resource'}"/></button>
          <a class="btn btn-ghost" href="${ctx}/manage/resources">Cancel</a>
        </div>
      </form>
    </c:otherwise>
  </c:choose>
</t:page>
