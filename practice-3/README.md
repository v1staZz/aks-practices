# Практика №3 — REST

## Что сделали

Мы добавили REST API к первой работе. Веб-формы и API используют один [SupportService](src/main/java/ru/aks/support/service/SupportService.java), поэтому правила создания и удаления записей действуют в обоих интерфейсах.

Выбрали **JAX-RS**, так как приложение уже работает на GlassFish и использует EJB. Маршруты описали в [SupportApi](src/main/java/ru/aks/support/api/SupportApi.java) через `@Path` и HTTP-аннотации. В Spring REST для этого использовали бы `@RestController` и конвертеры Spring MVC, что удобнее для проекта второй работы.

Списки доступны по `/api/teams` и `/api/tickets`. Для отдельной записи к пути добавляется ID. API поддерживает `GET`, `POST`, `PUT` и `DELETE`. `Content-Type` обозначает формат тела запроса, `Accept` — желаемый формат ответа. В XML-ответ добавляем инструкцию `xml-stylesheet`. По ней [support.xsl](src/main/webapp/xsl/support.xsl) строит списки и карточки со ссылками.

## Как запустить

Нужны **JDK 21, Maven, PostgreSQL 16 и GlassFish 7.0.25 Jakarta EE Platform**. Команды для PowerShell выполняются из папки с `pom.xml`.

**1. Подготовить базу.** В первом подключении нужен пароль администратора `postgres`. Если роль `aks` уже есть, пропускаем команду `CREATE ROLE`. Для подключения под `aks` используем локальный учебный пароль `aks_demo`. Базу создаём и заполняем один раз.

```powershell
$psql = "$env:ProgramFiles\PostgreSQL\16\bin\psql.exe"
& $psql -h 127.0.0.1 -U postgres -d postgres -v ON_ERROR_STOP=1 -c "CREATE ROLE aks LOGIN PASSWORD 'aks_demo';"
& $psql -h 127.0.0.1 -U postgres -d postgres -v ON_ERROR_STOP=1 -c "CREATE DATABASE aks_support_rest OWNER aks;"
& $psql -h 127.0.0.1 -U aks -d aks_support_rest -v ON_ERROR_STOP=1 -f .\db\init.sql
```

**2. Подключить GlassFish и развернуть WAR.** В примере GlassFish расположен в `C:\dev\glassfish7`. Драйвер PostgreSQL 42.7.7 помещаем в `glassfish\domains\domain1\lib` внутри этой папки перед запуском. Если домен уже работает, начинаем с настройки пула. Пул и JDBC-ресурс создаём один раз. [Скачать GlassFish 7](https://glassfish.org/download_gf7.html) · [Скачать JDBC-драйвер](https://repo.maven.apache.org/maven2/org/postgresql/postgresql/42.7.7/postgresql-42.7.7.jar)

```powershell
$asadmin = "C:\dev\glassfish7\bin\asadmin.bat"
& $asadmin start-domain domain1
& $asadmin create-jdbc-connection-pool --datasourceclassname org.postgresql.xa.PGXADataSource --restype javax.sql.XADataSource --property 'serverName=127.0.0.1:portNumber=5432:databaseName=aks_support_rest:user=aks:password=aks_demo' SupportRestPool
& $asadmin ping-connection-pool SupportRestPool
& $asadmin create-jdbc-resource --connectionpoolid SupportRestPool jdbc/SupportRestDB
mvn package
& $asadmin deploy --force=true --name support-rest --contextroot support-rest .\target\support-rest.war
```

## Как проверить

**1. Получить список заявок в двух форматах.** Первые две команды возвращают одни и те же записи. В ответе XML сразу после декларации должна быть строка `<?xml-stylesheet ...?>` со ссылкой на `/support-rest/xsl/support.xsl`.

```powershell
$api = "http://localhost:8080/support-rest/api"
curl.exe -i -H "Accept: application/json" "$api/tickets"
curl.exe -i -H "Accept: application/xml" "$api/tickets"
```

**2. Создать заявку из JSON и изменить из XML.** После `POST` приложение возвращает новую заявку с ID. `PUT` по этому ID возвращает XML с новым статусом `CLOSED`. Удаление временной записи возвращает HTTP 204.

```powershell
$body = @{title="Check SSH"; description="Review the log"; status="OPEN"; teamId=1} | ConvertTo-Json
$created = Invoke-RestMethod -Method Post -Uri "$api/tickets" -ContentType "application/json" -Headers @{Accept="application/json"} -Body $body
$uri = "$api/tickets/$($created.id)"
$xml = "<ticket><title>Check SSH</title><description>Review the log</description><status>CLOSED</status><teamId>1</teamId></ticket>"
Invoke-RestMethod -Method Put -Uri $uri -ContentType "application/xml" -Headers @{Accept="application/xml"} -Body $xml
curl.exe -i -X DELETE $uri
```

**3. Проверить навигацию XSLT.** Открыть [список заявок в HTML](http://localhost:8080/support-rest/api/tickets?format=html) и пройти по ссылкам от заявки к команде и обратно к списку. Здесь тот же XSLT выполняется на сервере. [XML со ссылкой на XSLT](http://localhost:8080/support-rest/api/tickets?format=xml) можно открыть в браузере с поддержкой этого преобразования.

## Как мы проверили

На Linux развернули WAR в GlassFish и выполнили все операции с командами и заявками в обоих форматах. Проверили `201` с `Location` при создании, `204` при удалении, `404` после удаления и `409` при попытке удалить команду с заявками. В PostgreSQL увидели изменённый статус, а в XSLT проверили ссылки на списки и отдельные записи.
