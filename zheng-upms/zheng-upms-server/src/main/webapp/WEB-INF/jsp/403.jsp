<%@ page contentType="text/html; charset=utf-8"%>
<%@ taglib uri="http://java.sun.com/jstl/core_rt" prefix="c"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/fmt" prefix="fmt"%>
<%@ taglib uri="http://java.sun.com/jsp/jstl/functions" prefix="fn"%>
<%@ taglib uri="http://www.springframework.org/tags" prefix="spring"%>
<%@ taglib uri="http://www.springframework.org/tags/form" prefix="form"%>
<c:set var="basePath" value="${pageContext.request.contextPath}"/>
<!DOCTYPE html>
<html>
<head>
<meta charset="utf-8"/>
<title><spring:message code="403"/></title>
</head>
<body>
<c:if test="${requestHeader == 'ajax'}">
    <h5 style="padding-bottom: 10px;">没有权限！</h5>
</c:if>
<c:if test="${requestHeader != 'ajax'}">
<h2>403 禁止访问</h2>
<hr />
<p>您没有权限访问该资源，请联系管理员。</p>
</c:if>
</body>
</html>
