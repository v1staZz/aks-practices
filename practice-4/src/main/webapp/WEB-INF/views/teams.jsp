<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="heading" value="Команды поддержки"/>
<c:set var="teamId" value="${saveFailed ? param.id : editing.id}"/>
<%@ include file="start.jspf" %>
<h2>${empty teamId ? 'Добавить команду' : 'Редактировать команду'}</h2>
<form method="post" action="${teamsUrl}">
  <input type="hidden" name="operation" value="save">
  <input type="hidden" name="id" value="<c:out value='${teamId}'/>">
  <label>Название
    <input name="name" maxlength="100" required value="<c:out value='${saveFailed ? param.name : editing.name}'/>">
  </label>
  <label>Электронная почта
    <input name="email" type="email" maxlength="254" required value="<c:out value='${saveFailed ? param.email : editing.email}'/>">
  </label>
  <button type="submit">Сохранить</button>
  <c:if test="${not empty teamId}"><a href="${teamsUrl}">Отменить</a></c:if>
</form>
<h2>Список команд</h2>
<c:choose>
  <c:when test="${empty teams}"><p>Команд пока нет.</p></c:when>
  <c:otherwise>
    <div class="table-wrap">
      <table>
        <thead><tr><th>ID</th><th>Название</th><th>Почта</th><th>Действия</th></tr></thead>
        <tbody>
        <c:forEach var="team" items="${teams}">
          <c:url var="editUrl" value="/teams"><c:param name="edit" value="${team.id}"/></c:url>
          <tr>
            <td>${team.id}</td>
            <td><c:out value="${team.name}"/></td>
            <td><c:out value="${team.email}"/></td>
            <td class="actions">
              <a href="${editUrl}">Изменить</a>
              <form method="post" action="${teamsUrl}">
                <input type="hidden" name="operation" value="delete">
                <input type="hidden" name="id" value="${team.id}">
                <button type="submit">Удалить</button>
              </form>
            </td>
          </tr>
        </c:forEach>
        </tbody>
      </table>
    </div>
  </c:otherwise>
</c:choose>
</main>
</body>
</html>
