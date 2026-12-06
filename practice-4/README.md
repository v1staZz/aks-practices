# Практика №4 по АКС — JMS

В четвёртой работе мы продолжили приложение «Заявки техподдержки» из третьей практики. Добавили журнал изменений и уведомление по почте. В журнал идут изменения команд и заявок. Письмо отправляется команде, когда заявка переходит в статус «Закрыта».

## Как устроили журнал и уведомления

1. **Записываем, что изменилось.** В [audit.sql](db/audit.sql) добавили таблицу `change_log`. В ней хранятся ID события, время записи, операция, тип и ID сущности и JSON со значениями полей. По `before` и `after` видно, что поменялось и какие данные были у удалённой записи.
2. **Публикуем событие.** [SupportService](src/main/java/ru/aks/support/service/SupportService.java) обслуживает и веб-формы, и REST. Добавление, обновление и удаление проходят через него. После изменения отправляем в [ChangePublisher](src/main/java/ru/aks/support/messaging/ChangePublisher.java) снимки записи до и после операции. Если поля остались прежними, новое событие не создаём.
3. **Доставляем одно событие двум обработчикам.** Выбрали **Topic** `jms/SupportEvents`, потому что событие нужно получить и журналу, и почтовому обработчику. В очереди одно сообщение обычно получает один из потребителей. У Topic сделали две отдельные постоянные подписки — `change-log` и `ticket-mail`.
4. **Проверяем сообщение и пишем в журнал.** Отправляем `TextMessage` с JSON. В [ChangeMessages](src/main/java/ru/aks/support/messaging/ChangeMessages.java) проверяем тип сообщения, в [ChangeEvent](src/main/java/ru/aks/support/messaging/ChangeEvent.java) — поля и снимки. Например, для удаления обязателен `before`, а `after` должен быть `null`. [ChangeLogListener](src/main/java/ru/aks/support/messaging/ChangeLogListener.java) сохраняет событие. Первичный ключ по `event_id` защищает журнал от повторной записи одного события.
5. **Отправляем письмо при закрытии.** [TicketMailListener](src/main/java/ru/aks/support/messaging/TicketMailListener.java) проверяет, что это `UPDATE` заявки и что статус изменился на `CLOSED`. Адрес берём из текущей команды. Если отредактировать описание уже закрытой заявки, это изменение попадёт в журнал, а второго письма не будет.

Изменение данных и публикация события выполняются в одной транзакции JTA. GlassFish координирует PostgreSQL и брокер через XA. Поэтому событие должно попасть к подписчикам только после успешного сохранения. Запись журнала и отправка письма происходят позже, когда сообщение обработают MDB.

## Как проверили

Проверку выполнили на Linux с GlassFish 7, PostgreSQL 16 и Mailpit. Команду создали через REST, заявку — через обычную веб-форму. Закрыли заявку через REST и проверили результат двумя способами:

- В `change_log` была запись `UPDATE` со статусами `OPEN` в `before` и `CLOSED` в `after`.
- В Mailpit пришло письмо с номером заявки на адрес команды. После изменения темы у закрытой заявки журнал пополнился, а число писем осталось прежним.

Также проверили создание, обновление и удаление обоих типов записей. У события `DELETE` видны старые данные записи. Отправили в Topic нетекстовое сообщение и JSON с пропущенными полями. Оба обработчика пропустили их, в журнале новых строк не появилось. На тестовой базе отдельно вызвали ошибку при завершении транзакции. Заявка откатилась, события об её создании в журнале не было.

Для просмотра журнала использовали такой запрос.

```sql
SELECT logged_at, operation, entity_type, entity_id,
       payload::jsonb -> 'before' AS before,
       payload::jsonb -> 'after' AS after
FROM change_log
ORDER BY logged_at, event_id;
```

## Воспроизведение запуска

Понадобятся JDK 21, Maven, полная сборка GlassFish 7.0.25 и PostgreSQL 16. Для почты используем локальный Mailpit. JDBC-драйвер PostgreSQL размещаем в `glassfish/domains/domain1/lib`, как в первой практике.

### 1. База и поддержка XA

Для четвёртой работы создаём отдельную базу `aks_support_jms`. Если уже выполнялись прошлые работы, используем существующего пользователя `aks` с учебным паролем `aks_demo`. В новой установке его создаём от имени `postgres` командой `CREATE ROLE aks LOGIN PASSWORD 'aks_demo'`.

Для локального стенда включаем подготовленные транзакции. Команда `ALTER SYSTEM` изменяет настройку установленного экземпляра PostgreSQL. Чтобы она вступила в силу, один раз перезапускаем службу PostgreSQL.

```powershell
$psql = "$env:ProgramFiles\PostgreSQL\16\bin\psql.exe"
& $psql -h 127.0.0.1 -U postgres -d postgres -v ON_ERROR_STOP=1 -c "ALTER SYSTEM SET max_prepared_transactions = 10;"
```

На Windows службу можно перезапустить через **Службы → PostgreSQL 16 → Перезапустить**. Затем проверяем настройку, создаём базу и выполняем оба скрипта из папки проекта. Скрипты запускаем один раз для пустой базы. [Подготовленные транзакции PostgreSQL](https://www.postgresql.org/docs/16/sql-prepare-transaction.html)

```powershell
& $psql -h 127.0.0.1 -U postgres -d postgres -c "SHOW max_prepared_transactions;"
& $psql -h 127.0.0.1 -U postgres -d postgres -v ON_ERROR_STOP=1 -c "CREATE DATABASE aks_support_jms OWNER aks;"
& $psql -h 127.0.0.1 -U aks -d aks_support_jms -v ON_ERROR_STOP=1 -f .\db\init.sql -f .\db\audit.sql
```

### 2. Почта для проверки

Mailpit принимает тестовые письма по SMTP на порту 1025 и показывает их на [localhost:8025](http://localhost:8025). Если используется Docker, запускаем контейнер с портами, открытыми на локальном интерфейсе. [Документация Mailpit](https://mailpit.axllent.org/docs/install/docker/)

```powershell
docker run --name aks-mailpit -d -p 127.0.0.1:1025:1025 -p 127.0.0.1:8025:8025 axllent/mailpit:v1.27.4
```

Также можно запустить [готовый исполняемый файл Mailpit](https://github.com/axllent/mailpit/releases/tag/v1.27.4) с параметрами `--listen 127.0.0.1:8025 --smtp 127.0.0.1:1025`.

### 3. Ресурсы GlassFish и развёртывание

В примере GlassFish находится в `%LOCALAPPDATA%\AKS`. Домен запускаем, если он остановлен. JDBC- и JMS-ресурсы создаём один раз. В JMS создаём физический Topic `SupportEvents`, затем JNDI-ресурс назначения и фабрику подключений. [Команды GlassFish](https://glassfish.org/docs/7.1.1/reference-manual.html#create-jms-resource)

```powershell
$asadmin = "$env:LOCALAPPDATA\AKS\glassfish7\bin\asadmin.bat"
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

Открываем [веб-формы](http://localhost:8080/support-jms/) или [REST-список заявок](http://localhost:8080/support-jms/api/tickets). Для простой демонстрации берём команду «Инфраструктура», создаём для неё заявку со статусом «Открыта» и затем меняем статус на «Закрыта». Запись можно посмотреть в PostgreSQL, а письмо — в Mailpit.
