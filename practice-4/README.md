# Практика №4 — JMS

## Что сделали

Мы продолжили REST-версию приложения. При создании, редактировании или удалении команды либо заявки [SupportService](src/main/java/ru/aks/support/service/SupportService.java) отправляет событие в `jms/SupportEvents`. В сообщении записываем операцию, тип и ID сущности, а также значения полей до и после изменения.

Выбрали **Topic**, чтобы одно событие получили оба обработчика. [ChangeLogListener](src/main/java/ru/aks/support/messaging/ChangeLogListener.java) проверяет сообщение и пишет его в `change_log`. [TicketMailListener](src/main/java/ru/aks/support/messaging/TicketMailListener.java) отправляет письмо на адрес команды, если заявка перешла в `CLOSED`. Повторное сохранение закрытой заявки не считается новым закрытием.

Изменение данных и публикацию сообщения выполняем в одной транзакции JTA. GlassFish координирует PostgreSQL и брокер через XA. Обработчики получают событие после успешного сохранения, поэтому откат изменения не оставляет лишней записи в журнале.

## Как запустить

Нужны **JDK 21, Maven, PostgreSQL 16, GlassFish 7.0.25 Jakarta EE Platform и Mailpit**. Команды для PowerShell выполняются из папки с `pom.xml`.

**1. Подготовить PostgreSQL.** Проверяем `SHOW max_prepared_transactions`. Если значение равно `0`, выполняем `ALTER SYSTEM` на локальном стенде и перезапускаем службу PostgreSQL. После перезапуска повторный `SHOW` должен показать `10`. Подключаемся под администратором `postgres`.

```powershell
$psql = "$env:ProgramFiles\PostgreSQL\16\bin\psql.exe"
& $psql -h 127.0.0.1 -U postgres -d postgres -c "SHOW max_prepared_transactions;"
& $psql -h 127.0.0.1 -U postgres -d postgres -v ON_ERROR_STOP=1 -c "ALTER SYSTEM SET max_prepared_transactions = 10;"
```

Создаём отдельную базу. Если роль `aks` уже есть, пропускаем команду `CREATE ROLE`. Для подключения под `aks` используем локальный учебный пароль `aks_demo`. Оба SQL-скрипта выполняем один раз для пустой базы.

```powershell
& $psql -h 127.0.0.1 -U postgres -d postgres -v ON_ERROR_STOP=1 -c "CREATE ROLE aks LOGIN PASSWORD 'aks_demo';"
& $psql -h 127.0.0.1 -U postgres -d postgres -v ON_ERROR_STOP=1 -c "CREATE DATABASE aks_support_jms OWNER aks;"
& $psql -h 127.0.0.1 -U aks -d aks_support_jms -v ON_ERROR_STOP=1 -f .\db\init.sql -f .\db\audit.sql
```

**2. Запустить Mailpit.** Для локальной проверки почту принимает Mailpit на порту 1025. Письма появляются в его [веб-интерфейсе](http://localhost:8025/). Можно запустить контейнер или [отдельный файл Mailpit](https://github.com/axllent/mailpit/releases/tag/v1.27.4) с параметрами `--listen 127.0.0.1:8025 --smtp 127.0.0.1:1025`.

```powershell
docker run --name aks-mailpit -d -p 127.0.0.1:1025:1025 -p 127.0.0.1:8025:8025 axllent/mailpit:v1.27.4
```

**3. Настроить GlassFish.** В примере GlassFish расположен в `C:\dev\glassfish7`. Драйвер PostgreSQL 42.7.7 помещаем в `glassfish\domains\domain1\lib` внутри этой папки перед запуском. Если домен уже работает, начинаем с настройки пула. JDBC- и JMS-ресурсы создаём один раз. [Скачать GlassFish 7](https://glassfish.org/download_gf7.html) · [Скачать JDBC-драйвер](https://repo.maven.apache.org/maven2/org/postgresql/postgresql/42.7.7/postgresql-42.7.7.jar)

```powershell
$asadmin = "C:\dev\glassfish7\bin\asadmin.bat"
& $asadmin start-domain domain1
& $asadmin create-jdbc-connection-pool --datasourceclassname org.postgresql.xa.PGXADataSource --restype javax.sql.XADataSource --property 'serverName=127.0.0.1:portNumber=5432:databaseName=aks_support_jms:user=aks:password=aks_demo' SupportJmsPool
& $asadmin ping-connection-pool SupportJmsPool
& $asadmin create-jdbc-resource --connectionpoolid SupportJmsPool jdbc/SupportJmsDB
& $asadmin create-jmsdest --desttype topic SupportEvents
& $asadmin create-jms-resource --restype jakarta.jms.Topic --property Name=SupportEvents jms/SupportEvents
& $asadmin create-jms-resource --restype jakarta.jms.ConnectionFactory jms/SupportEventsFactory
mvn package
& $asadmin deploy --force=true --name support-jms --contextroot support-jms .\target\support-jms.war
```

## Как проверить

1. Открыть [формы приложения](http://localhost:8080/support-jms/), создать открытую заявку для команды «Инфраструктура» и запомнить её ID.
2. Изменить статус на «Закрыта». В [Mailpit](http://localhost:8025/) появится письмо с этим ID в теме и адресом `infra@example.test` в получателях.
3. Выполнить запрос ниже в базе `aks_support_jms`. Для этого ID будут видны `CREATE` и `UPDATE`. У обновления статус в `before` будет `OPEN`, а в `after` — `CLOSED`.
4. Изменить тему закрытой заявки. В журнале появится ещё одно обновление, число писем останется прежним. После удаления заявки в журнал добавится `DELETE`.

```sql
SELECT operation, entity_type, entity_id,
       payload::jsonb -> 'before' AS before,
       payload::jsonb -> 'after' AS after
FROM change_log
ORDER BY logged_at, event_id;
```

## Как мы проверили

На Linux провели этот сценарий на GlassFish, PostgreSQL и Mailpit. Изменения делали и через форму, и через REST. Проверили снимки до и после, письмо о закрытии и удаление. Отдельно передали в Topic нетекстовое сообщение и JSON с пропущенными полями. Обработчики пропустили оба. При ошибке на этапе завершения транзакции проверили откат заявки и отсутствие записи об этом изменении.
