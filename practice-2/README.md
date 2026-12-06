# Практика №2 — Spring

## Что сделал

Взял модель команд и заявок из первой работы и разработал приложение на Spring MVC. [Скрипт init.sql](db/init.sql) создаёт две таблицы и заполняет их примерами. В классе [Ticket](src/main/java/ru/aks/support/data/Ticket.java) через `@ManyToOne` указал, к какой команде относится заявка.

[SupportController](src/main/java/ru/aks/support/web/SupportController.java) принимает формы и передаёт данные в [SupportService](src/main/java/ru/aks/support/service/SupportService.java). Сервис пометил `@Service`. Репозитории указал в конструкторе, чтобы Spring передавал их при создании сервиса. Для операций записи указал `@Transactional`, а [репозиторий заявок](src/main/java/ru/aks/support/data/TicketRepository.java) выполняет запросы через Spring Data JPA и Hibernate. В [настройках](src/main/resources/application.properties) указал `ddl-auto=validate`. Таблицы создаёт SQL-скрипт, а Hibernate сверяет их с сущностями при запуске.

## Как запустить

Нужны **JDK 21, Maven и PostgreSQL 16**. Spring Boot запускает Tomcat вместе с приложением. Команды выполняются в PowerShell из папки с `pom.xml`.

**1. Подготовить базу.** Для подключения под `postgres` нужен пароль администратора. Если роль `aks` уже существует, команду `CREATE ROLE` можно пропустить. Локальный учебный пароль для `aks` — `aks_demo`. База создаётся и заполняется один раз.

```powershell
$psql = "$env:ProgramFiles\PostgreSQL\16\bin\psql.exe"
& $psql -h 127.0.0.1 -U postgres -d postgres -v ON_ERROR_STOP=1 -c "CREATE ROLE aks LOGIN PASSWORD 'aks_demo';"
& $psql -h 127.0.0.1 -U postgres -d postgres -v ON_ERROR_STOP=1 -c "CREATE DATABASE aks_support_spring OWNER aks;"
& $psql -h 127.0.0.1 -U aks -d aks_support_spring -v ON_ERROR_STOP=1 -f .\db\init.sql
```

**2. Собрать JAR и запустить.**

```powershell
mvn package
java -jar .\target\support-spring-1.0.jar
```

В журнале запуска появится сообщение о старте Tomcat на порту 8081. После этого доступна [страница приложения](http://localhost:8081/).

## Как проверяем

1. В «Командах» создать команду «Linux», затем переименовать её в «Linux L2». Новое название появится в списке.
2. Создать для неё заявку «Проверить SSH» и изменить статус на «Закрыта». В списке отобразятся «Linux L2» и новый статус.
3. Попробовать удалить команду до удаления заявки. Приложение покажет причину отказа. Затем удалить заявку и команду.

## Результат проверки

Проверка на Linux прошла для всех четырёх операций с заявками и командами. После смены статуса запрос вернул `CLOSED` из PostgreSQL. При попытке удалить команду с привязанной заявкой приложение вернуло сообщение с причиной отказа.

```sql
SELECT t.id, t.status, s.name
FROM ticket t JOIN support_team s ON s.id = t.team_id
ORDER BY t.id;
```
