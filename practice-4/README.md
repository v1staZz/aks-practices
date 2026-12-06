# Практика №4 — JMS

## Что сделал

Добавил журнал изменений и почтовые уведомления в REST-версию приложения. После изменения команды или заявки [SupportService](src/main/java/ru/aks/support/service/SupportService.java) публикует событие в `jms/SupportEvents`. Это `TextMessage` с JSON. Внутри указаны операция, тип и ID сущности и два снимка — `before` и `after`. При удалении остаётся только `before`.

Выбрал **Topic** с двумя подписками. Одно и то же событие получают обработчик журнала и обработчик почты. [ChangeLogListener](src/main/java/ru/aks/support/messaging/ChangeLogListener.java) проверяет сообщение и пишет его в `change_log`. [TicketMailListener](src/main/java/ru/aks/support/messaging/TicketMailListener.java) отправляет письмо на адрес команды, если заявка перешла в `CLOSED`. Повторное сохранение закрытой заявки не считается новым закрытием.

Обновление записи и отправка события входят в одну транзакцию JTA. PostgreSQL и брокер участвуют в ней через XA. Например, если сохранение заявки сорвётся при фиксации транзакции, сообщение о создании тоже откатится.

## Как запустить

Нужны **JDK 21, Maven, PostgreSQL 16, GlassFish 7.0.25 Jakarta EE Platform и Mailpit**. Команды для PowerShell выполняются из папки с `pom.xml`.

**1. Подготовить PostgreSQL.** Сначала проверить значение `max_prepared_transactions`. Для XA оно должно быть больше нуля.

```powershell
$psql = "$env:ProgramFiles\PostgreSQL\16\bin\psql.exe"
& $psql -h 127.0.0.1 -U postgres -d postgres -c "SHOW max_prepared_transactions;"
```

Только если команда показала `0`, на учебном экземпляре PostgreSQL выполнить следующую команду. Затем перезапустить PostgreSQL и убедиться, что `SHOW` возвращает `10`.

```powershell
& $psql -h 127.0.0.1 -U postgres -d postgres -v ON_ERROR_STOP=1 -c "ALTER SYSTEM SET max_prepared_transactions = 10;"
```

Для работы нужна отдельная база. Если роль `aks` уже существует, команду `CREATE ROLE` можно пропустить. Локальный учебный пароль для `aks` — `aks_demo`. Оба SQL-скрипта выполняются один раз для пустой базы.

```powershell
& $psql -h 127.0.0.1 -U postgres -d postgres -v ON_ERROR_STOP=1 -c "CREATE ROLE aks LOGIN PASSWORD 'aks_demo';"
& $psql -h 127.0.0.1 -U postgres -d postgres -v ON_ERROR_STOP=1 -c "CREATE DATABASE aks_support_jms OWNER aks;"
& $psql -h 127.0.0.1 -U aks -d aks_support_jms -v ON_ERROR_STOP=1 -f .\db\init.sql -f .\db\audit.sql
```

**2. Запустить Mailpit.** Для локальной проверки почту принимает Mailpit на порту 1025. Письма появляются в его [веб-интерфейсе](http://localhost:8025/). Можно запустить контейнер или [отдельный файл Mailpit](https://github.com/axllent/mailpit/releases/tag/v1.27.4) с параметрами `--listen 127.0.0.1:8025 --smtp 127.0.0.1:1025`.

```powershell
docker run --name aks-mailpit -d -p 127.0.0.1:1025:1025 -p 127.0.0.1:8025:8025 axllent/mailpit:v1.27.4
```

**3. Настроить GlassFish.** В примере GlassFish расположен в `C:\dev\glassfish7`. Перед запуском драйвер PostgreSQL 42.7.7 нужно положить в `glassfish\domains\domain1\lib` внутри папки GlassFish. Если домен уже работает, шаг запуска домена можно пропустить. JDBC- и JMS-ресурсы нужно создать один раз. [Скачать GlassFish 7](https://glassfish.org/download_gf7.html) · [Скачать JDBC-драйвер](https://repo.maven.apache.org/maven2/org/postgresql/postgresql/42.7.7/postgresql-42.7.7.jar)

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

## Как проверяем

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

## Результат проверки

В прогоне на Linux заявка была создана из веб-формы и закрыта через REST. В журнале остались оба статуса, `OPEN` и `CLOSED`, а в Mailpit пришло одно письмо на адрес команды. Редактирование закрытой заявки добавило строку в журнал, число писем осталось прежним.

Откат проверен на тестовой базе. Отложенный триггер вызвал ошибку при завершении транзакции, после чего записи не появилось ни в `ticket`, ни в `change_log`. Обработчики также пропустили нетекстовое сообщение и JSON без обязательных полей.
