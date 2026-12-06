<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="heading" value="Заявки техподдержки"/>
<c:set var="ticketId" value="${saveFailed ? param.id : editing.id}"/>
<%@ include file="start.jspf" %>
<h2>${empty ticketId ? 'Добавить заявку' : 'Редактировать заявку'}</h2>
<c:choose>
  <c:when test="${empty teams}">
    <p>Чтобы завести заявку, сначала <a href="${teamsUrl}">создайте команду</a>.</p>
  </c:when>
  <c:otherwise>
    <form method="post" action="${ticketsUrl}">
      <input type="hidden" name="operation" value="save">
      <input type="hidden" name="id" value="<c:out value='${ticketId}'/>">
      <label>Тема
        <input name="title" maxlength="150" required value="<c:out value='${saveFailed ? param.title : editing.title}'/>">
      </label>
      <label>Описание
        <textarea name="description" rows="3" maxlength="1000" required><c:out value="${saveFailed ? param.description : editing.description}"/></textarea>
      </label>
      <label>Команда
        <select name="teamId" required>
          <option value="">Выберите команду</option>
          <c:forEach var="team" items="${teams}">
            <option value="${team.id}" ${(saveFailed ? team.id.toString() eq param.teamId : team.id eq editing.team.id) ? 'selected' : ''}><c:out value="${team.name}"/></option>
          </c:forEach>
        </select>
      </label>
      <label>Статус
        <select name="status" required>
          <c:forEach var="status" items="${statuses}">
            <option value="${status.name()}" ${(saveFailed ? status.name() eq param.status : status eq editing.status) ? 'selected' : ''}><c:out value="${status.label}"/></option>
          </c:forEach>
        </select>
      </label>
      <button type="submit">Сохранить</button>
      <c:if test="${not empty ticketId}"><a href="${ticketsUrl}">Отменить</a></c:if>
    </form>
  </c:otherwise>
</c:choose>
<h2>Список заявок</h2>
<c:choose>
  <c:when test="${empty tickets}"><p>Заявок пока нет.</p></c:when>
  <c:otherwise>
    <div class="table-wrap">
      <table>
        <thead><tr><th>ID</th><th>Тема</th><th>Описание</th><th>Команда</th><th>Статус</th><th>Действия</th></tr></thead>
        <tbody>
        <c:forEach var="ticket" items="${tickets}">
          <c:url var="editUrl" value="/tickets"><c:param name="edit" value="${ticket.id}"/></c:url>
          <tr>
            <td>${ticket.id}</td>
            <td><c:out value="${ticket.title}"/></td>
            <td><c:out value="${ticket.description}"/></td>
            <td><c:out value="${ticket.team.name}"/></td>
            <td><c:out value="${ticket.status.label}"/></td>
            <td class="actions">
              <a href="${editUrl}">Изменить</a>
              <form method="post" action="${ticketsUrl}">
                <input type="hidden" name="operation" value="delete">
                <input type="hidden" name="id" value="${ticket.id}">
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
