# Практика №1 — Jakarta EE

## Что сделали

Мы сделали приложение для учёта заявок техподдержки. В двух разделах — «Заявки» и «Команды» — можно смотреть, добавлять, изменять и удалять записи.

У команды могут быть несколько заявок, поэтому внешний ключ находится в таблице заявок. `ticket.team_id` ссылается на `support_team.id`. В Java эту связь описали через `@ManyToOne` в [Ticket.java](src/main/java/ru/aks/support/data/Ticket.java). [Скрипт init.sql](db/init.sql) создаёт таблицы и заполняет их примерами.

Форму принимает [SupportServlet](src/main/java/ru/aks/support/web/SupportServlet.java), а правила работы с данными находятся в [SupportService](src/main/java/ru/aks/support/service/SupportService.java). Это сессионный EJB с `@Stateless`. Он обращается к PostgreSQL через JPA, а данные для страницы сервлет передаёт в JSP. Например, сервис блокирует удаление команды, пока к ней привязаны заявки. Эту связь дополнительно защищает внешний ключ в БД.

## Как запустить

Нужны **JDK 21, Maven, PostgreSQL 16 и GlassFish 7.0.25 Jakarta EE Platform**. Команды для PowerShell выполняются из папки с `pom.xml`. Если PostgreSQL настроен на ручной запуск, сначала запускаем его службу.

**1. Подготовить базу.** В первом подключении нужен пароль администратора `postgres`. Если роль `aks` уже есть, пропускаем команду `CREATE ROLE`. Для подключения под `aks` используем локальный учебный пароль `aks_demo`. Базу создаём и заполняем один раз.

```powershell
$psql = "$env:ProgramFiles\PostgreSQL\16\bin\psql.exe"
& $psql -h 127.0.0.1 -U postgres -d postgres -v ON_ERROR_STOP=1 -c "CREATE ROLE aks LOGIN PASSWORD 'aks_demo';"
& $psql -h 127.0.0.1 -U postgres -d postgres -v ON_ERROR_STOP=1 -c "CREATE DATABASE aks_support OWNER aks;"
& $psql -h 127.0.0.1 -U aks -d aks_support -v ON_ERROR_STOP=1 -f .\db\init.sql
```

**2. Подключить GlassFish и развернуть WAR.** В примере GlassFish распакован в `C:\dev\glassfish7`. Драйвер PostgreSQL 42.7.7 помещаем в `glassfish\domains\domain1\lib` внутри этой папки перед запуском. Пул и JDBC-ресурс создаём один раз. [Скачать GlassFish 7](https://glassfish.org/download_gf7.html) · [Скачать JDBC-драйвер](https://repo.maven.apache.org/maven2/org/postgresql/postgresql/42.7.7/postgresql-42.7.7.jar)

```powershell
$asadmin = "C:\dev\glassfish7\bin\asadmin.bat"
& $asadmin start-domain domain1
& $asadmin create-jdbc-connection-pool --datasourceclassname org.postgresql.xa.PGXADataSource --restype javax.sql.XADataSource --property 'serverName=127.0.0.1:portNumber=5432:databaseName=aks_support:user=aks:password=aks_demo' SupportPool
& $asadmin ping-connection-pool SupportPool
& $asadmin create-jdbc-resource --connectionpoolid SupportPool jdbc/SupportDB
mvn package
& $asadmin deploy --force=true --name support --contextroot support .\target\support.war
```

При успешном развёртывании `support` появится в разделе **Applications** [консоли GlassFish](http://localhost:4848). Через этот же раздел можно загрузить WAR вручную.

## Как проверить

1. Открыть [приложение](http://localhost:8080/support/). В списках есть по две стартовые записи.
2. Создать команду «Linux L2» с почтой `linux@example.test`. Добавить ей заявку «Проверить SSH», затем изменить статус на «Закрыта». После обновления страницы статус сохраняется.
3. Попробовать удалить команду с заявкой. Появится сообщение, что заявки нужно удалить или переназначить. После удаления заявки команда удаляется.

## Как мы проверили

На Windows собрали и развернули WAR через `asadmin`. После изменения заявки «Проверить SSH» запрос в `psql` показал для записи №4 статус `CLOSED`. Полный цикл, включая удаление заявки и команды, проверили отдельно на Linux.

```sql
SELECT id, title, status FROM ticket ORDER BY id;
```
