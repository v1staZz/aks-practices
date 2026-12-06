# Практика №2 — Spring

## Что сделали

Мы взяли ту же модель команд и заявок, что в первой работе, и сделали приложение на Spring MVC. [Скрипт init.sql](db/init.sql) создаёт две таблицы и заполняет их примерами. В классе [Ticket](src/main/java/ru/aks/support/data/Ticket.java) через `@ManyToOne` указали, к какой команде относится заявка.

[SupportController](src/main/java/ru/aks/support/web/SupportController.java) принимает формы и передаёт данные в [SupportService](src/main/java/ru/aks/support/service/SupportService.java). Сервис зарегистрировали через `@Service`, чтобы Spring сам передавал ему репозитории. Запись обернули в `@Transactional`, а [репозиторий заявок](src/main/java/ru/aks/support/data/TicketRepository.java) выполняет запросы через Spring Data JPA и Hibernate. В [настройках](src/main/resources/application.properties) выставили `ddl-auto=validate`. Таблицы создаёт SQL-скрипт, а Hibernate сверяет их с сущностями при запуске.

## Как запустить

Нужны **JDK 21, Maven и PostgreSQL 16**. Spring Boot запускает Tomcat вместе с приложением. Команды выполняются в PowerShell из папки с `pom.xml`.

**1. Подготовить базу.** В первом подключении нужен пароль администратора `postgres`. Если роль `aks` уже есть, пропускаем команду `CREATE ROLE`. Для подключения под `aks` используем локальный учебный пароль `aks_demo`. Базу создаём и заполняем один раз.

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

## Как проверить

1. В «Командах» создать команду «Linux», затем переименовать её в «Linux L2». Новое название появится в списке.
2. Создать для неё заявку «Проверить SSH» и изменить статус на «Закрыта». В списке отобразятся «Linux L2» и новый статус.
3. Попробовать удалить команду до удаления заявки. Приложение покажет причину отказа. Затем удалить заявку и команду.

## Как мы проверили

На Linux прошли создание, чтение, изменение и удаление обеих сущностей. После смены статуса запустили запрос ниже и увидели `CLOSED` в PostgreSQL. Также проверили отказ при удалении команды с привязанной заявкой.

```sql
SELECT t.id, t.status, s.name
FROM ticket t JOIN support_team s ON s.id = t.team_id
ORDER BY t.id;
```
