# Практика №1 по АКС — Jakarta EE

Тема работы — учёт заявок техподдержки. В приложении два раздела, «Заявки» и «Команды». В каждом можно добавить, изменить или удалить запись. Проект собирается Maven на Java 21, запускается в GlassFish и хранит данные в PostgreSQL.

## Модель данных

У команды есть название и контактная почта. У заявки — тема, описание, статус и команда. Одна команда может вести несколько заявок, поэтому внешний ключ находится в таблице заявок — `ticket.team_id` ссылается на `support_team.id`. В классе [Ticket](src/main/java/ru/aks/support/data/Ticket.java) эта связь указана через `@ManyToOne`.

[Скрипт init.sql](db/init.sql) создаёт таблицы и добавляет по две записи в каждую. Удаление команды с заявками проверяется в сервисе, чтобы в форме появилось сообщение с причиной. В базе ту же связь защищает `ON DELETE RESTRICT`.

## Слои приложения

| Слой | За что отвечает |
|---|---|
| Данные | [SupportTeam](src/main/java/ru/aks/support/data/SupportTeam.java) и [Ticket](src/main/java/ru/aks/support/data/Ticket.java) описывают таблицы. В [persistence.xml](src/main/resources/META-INF/persistence.xml) указан ресурс `jdbc/SupportDB`. Адрес и параметры самой базы задаются в GlassFish, поэтому их можно изменить без пересборки WAR. |
| Бизнес-логика | [SupportService](src/main/java/ru/aks/support/service/SupportService.java) — сессионный EJB с `@Stateless`. Он проверяет данные и выполняет операции через `EntityManager`, а GlassFish управляет транзакциями. |
| Представление | [SupportServlet](src/main/java/ru/aks/support/web/SupportServlet.java) принимает запросы к `/tickets` и `/teams` и вызывает сервис. [JSP-страницы](src/main/webapp/WEB-INF/views) выводят формы и списки. |

## Проверка на заявке «Проверить SSH»

На Windows 11 я собрал `support.war`, проверил подключение GlassFish к PostgreSQL и развернул приложение через `asadmin`. В браузере создал заявку «Проверить SSH» для команды «Инфраструктура», затем поменял статус на «Закрыта». В PostgreSQL у заявки с `id = 4` появился статус `CLOSED`.

При сохранении формы приходит `POST`. Сервлет передаёт данные в `SupportService.saveTicket()`. Сервис находит заявку через `EntityManager` и меняет поле `status`. JPA записывает изменение в базу при завершении транзакции. После ответа `303 See Other` браузер снова открывает список через `GET`.

Отдельная проверка в Linux охватывала создание, редактирование и удаление команд и заявок. Попытка удалить команду с заявкой вернула сообщение о конфликте. После удаления заявки команда удалилась.

Запрос для просмотра заявок со статусами и названиями команд.

```sql
SELECT t.id, t.title, t.status, s.name AS team
FROM ticket AS t
JOIN support_team AS s ON s.id = t.team_id
ORDER BY t.id;
```

## Воспроизведение запуска

### 1. Запуск GlassFish

Для сборки нужны JDK 21 и Maven 3.9. Команды выполняются в PowerShell из папки с `pom.xml`.

В примере GlassFish 7.0.25 лежит в `C:\dev\glassfish7`, а JDBC-драйвер PostgreSQL 42.7.7 — в папке «Загрузки». [GlassFish](https://glassfish.org/download_gf7.html) · [JDBC-драйвер PostgreSQL](https://repo.maven.apache.org/maven2/org/postgresql/postgresql/42.7.7/postgresql-42.7.7.jar)

```powershell
java -version
mvn -version

$gf = "C:\dev\glassfish7"
$asadmin = Join-Path $gf "bin\asadmin.bat"
$domain = Join-Path $gf "glassfish\domains\domain1"

Copy-Item "$env:USERPROFILE\Downloads\postgresql-42.7.7.jar" (Join-Path $domain "lib")
& $asadmin start-domain domain1
```

Консоль администратора доступна по адресу [localhost:4848](http://localhost:4848).

### 2. Подготовка PostgreSQL

Создаём базу `aks_support` и пользователя `aks`. В первом вызове `psql` нужен пароль администратора `postgres`. Во втором используется локальный учебный пароль `aks_demo`.

```powershell
$psql = "$env:ProgramFiles\PostgreSQL\16\bin\psql.exe"

& $psql -h 127.0.0.1 -p 5432 -U postgres -d postgres -v ON_ERROR_STOP=1 `
    -c "CREATE ROLE aks LOGIN PASSWORD 'aks_demo';" `
    -c "CREATE DATABASE aks_support OWNER aks;"

& $psql -h 127.0.0.1 -p 5432 -U aks -d aks_support -v ON_ERROR_STOP=1 -f .\db\init.sql
```

Скрипт `init.sql` выполняется один раз для пустой базы.

<details>
<summary>Вариант запуска PostgreSQL в Docker</summary>

```powershell
docker run --name aks-postgres -e POSTGRES_DB=aks_support -e POSTGRES_USER=aks -e POSTGRES_PASSWORD=aks_demo -p 127.0.0.1:5432:5432 -v aks-pgdata:/var/lib/postgresql/data -d postgres:16
docker exec aks-postgres pg_isready -h 127.0.0.1 -U aks -d aks_support
```

После сообщения `accepting connections` загружаем схему и начальные данные.

```powershell
docker cp .\db\init.sql aks-postgres:/tmp/init.sql
docker exec aks-postgres psql -v ON_ERROR_STOP=1 -U aks -d aks_support -f /tmp/init.sql
```

Если на компьютере уже запущена PostgreSQL на порту 5432, для отдельного контейнера можно использовать `127.0.0.1:5433:5432`. В этом случае в настройках пула указывается порт 5433.

</details>

### 3. Подключение базы и развёртывание

В GlassFish создаём пул `SupportPool`, проверяем подключение и регистрируем JDBC-ресурс `jdbc/SupportDB`. Пул и ресурс создаются один раз для данного домена GlassFish.

```powershell
& $asadmin create-jdbc-connection-pool --datasourceclassname org.postgresql.xa.PGXADataSource --restype javax.sql.XADataSource --property 'serverName=127.0.0.1:portNumber=5432:databaseName=aks_support:user=aks:password=aks_demo' SupportPool
& $asadmin ping-connection-pool SupportPool
& $asadmin create-jdbc-resource --connectionpoolid SupportPool jdbc/SupportDB
```

Maven собирает WAR, а `asadmin` развёртывает его в контексте `/support`.

```powershell
mvn package
& $asadmin deploy --force=true --name support --contextroot support .\target\support.war
& $asadmin list-applications
```

Тот же WAR можно загрузить через **Applications → Deploy** в консоли администратора GlassFish с контекстом `/support`. После развёртывания приложение доступно по адресу [localhost:8080/support/](http://localhost:8080/support/).

На Linux и macOS используются те же аргументы `asadmin` и файлы `db/init.sql` и `target/support.war`. Драйвер PostgreSQL также размещается в `glassfish/domains/domain1/lib`.
