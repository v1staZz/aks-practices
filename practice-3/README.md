# Практика №3 по АКС — REST-сервис

Мы добавили API к приложению «Заявки техподдержки» из первой практики. Через HTTP можно получать списки команд и заявок, открывать отдельные записи, добавлять их, менять и удалять. Данные хранятся в PostgreSQL, а API и старые веб-формы обращаются к одному EJB-сервису.

## Почему выбрали JAX-RS

| | JAX-RS | REST в Spring MVC |
|---|---|---|
| Маршруты | `@Path` и аннотации `@GET`, `@POST`, `@PUT`, `@DELETE` | `@RestController`, `@GetMapping`, `@PostMapping` и другие аннотации Spring MVC |
| JSON и XML | Форматы заданы через `@Consumes` и `@Produces`. Тела запросов и ответов обрабатывают провайдеры JAX-RS | Тела запросов и ответов обрабатывают `HttpMessageConverter` |
| С каким проектом проще связать | С Jakarta EE и EJB из первой практики | Со Spring-сервисом из второй практики |

Выбрали **JAX-RS**, потому что расширяли первую работу. GlassFish уже содержит реализацию JAX-RS, а операции с БД оставили в [SupportService](src/main/java/ru/aks/support/service/SupportService.java). [Спецификация Jakarta REST](https://jakarta.ee/specifications/restful-ws/3.1/) · [Конвертеры Spring MVC](https://docs.spring.io/spring/reference/7.0/web/webmvc/message-converters.html)

## Маршруты

Пути приведены относительно контекста `/support-rest`.

| Метод | Путь команды | Путь заявки | Результат |
|---|---|---|---|
| GET | `/api/teams` | `/api/tickets` | Список, HTTP 200 |
| GET | `/api/teams/{id}` | `/api/tickets/{id}` | Одна запись, HTTP 200 |
| POST | `/api/teams` | `/api/tickets` | Новая запись, HTTP 201 и ссылка в `Location` |
| PUT | `/api/teams/{id}` | `/api/tickets/{id}` | Обновлённая запись, HTTP 200 |
| DELETE | `/api/teams/{id}` | `/api/tickets/{id}` | Удаление, HTTP 204 |

Для отсутствующей записи API возвращает 404. При попытке удалить команду с заявками возвращается 409.

В [ресурсе SupportApi](src/main/java/ru/aks/support/api/SupportApi.java) описали маршруты и вызовы бизнес-слоя. В [ApiModels](src/main/java/ru/aks/support/api/ApiModels.java) выделили поля, которые передаются по HTTP. У заявки по сети передаётся `teamId`, а связь с командой проверяется в сервисе.

`Content-Type` задаёт формат тела, которое отправляет клиент, а `Accept` — формат, в котором он хочет получить ответ. Запрос можно отправить в JSON, а результат получить в XML. JSON обрабатывает провайдер GlassFish. Для XML используем JAXB.

## Как работает просмотр XML

В [ApiDocumentWriter](src/main/java/ru/aks/support/api/ApiDocumentWriter.java) записали инструкцию `xml-stylesheet` сразу после декларации XML. Она указывает на [support.xsl](src/main/webapp/xsl/support.xsl) в статической части приложения. Шаблон строит списки и карточки. Из заявки можно перейти к её команде, а из карточки команды — к общему списку заявок.

- [XML со ссылкой на XSLT](http://localhost:8080/support-rest/api/tickets?format=xml)
- [HTML, сформированный тем же XSLT на сервере](http://localhost:8080/support-rest/api/tickets?format=html)

В браузере с поддержкой XSLT первый адрес открывается как страница. Для браузеров без клиентского XSLT предусмотрен второй адрес. [График отключения XSLT в Chrome](https://developer.chrome.com/docs/web-platform/deprecating-xslt)

## Запуск

Используем тот же JDK 21, Maven, GlassFish и PostgreSQL, что и в первой работе. Драйвер PostgreSQL должен лежать в `glassfish/domains/domain1/lib`. Ниже путь к GlassFish соответствует установке в `%LOCALAPPDATA%\AKS` на Windows.

### 1. Подготовка базы

В существующем PostgreSQL создаём отдельную базу `aks_support_rest`. Команды выполняются из папки проекта. Пользователь `aks` уже есть после первой практики. Для чистой установки его можно создать от имени `postgres` командой `CREATE ROLE aks LOGIN PASSWORD 'aks_demo'`.

```powershell
$psql = "$env:ProgramFiles\PostgreSQL\16\bin\psql.exe"
& $psql -h 127.0.0.1 -U postgres -d postgres -v ON_ERROR_STOP=1 -c "CREATE DATABASE aks_support_rest OWNER aks;"
& $psql -h 127.0.0.1 -U aks -d aks_support_rest -v ON_ERROR_STOP=1 -f .\db\init.sql
```

Скрипт загружаем один раз в пустую базу. Для подключения под `aks` используем локальный учебный пароль `aks_demo`.

### 2. Подключение GlassFish и развёртывание

Пул и JDBC-ресурс создаём один раз. В `persistence.xml` приложение обращается к `jdbc/SupportRestDB`.

```powershell
$asadmin = "$env:LOCALAPPDATA\AKS\glassfish7\bin\asadmin.bat"
& $asadmin start-domain domain1
& $asadmin create-jdbc-connection-pool --datasourceclassname org.postgresql.xa.PGXADataSource --restype javax.sql.XADataSource --property 'serverName=127.0.0.1:portNumber=5432:databaseName=aks_support_rest:user=aks:password=aks_demo' SupportRestPool
& $asadmin ping-connection-pool SupportRestPool
& $asadmin create-jdbc-resource --connectionpoolid SupportRestPool jdbc/SupportRestDB
mvn package
& $asadmin deploy --force=true --name support-rest --contextroot support-rest .\target\support-rest.war
```

Формы доступны по адресу [localhost:8080/support-rest/](http://localhost:8080/support-rest/).

## Проверка

На Linux запустили WAR в GlassFish и проверили API с PostgreSQL. Добавили и отредактировали команды и заявки в обоих форматах. Статус изменённой заявки проверили запросом к БД. Проверили удаление, ответ 404 для удалённой записи и 409 при попытке удалить команду с заявками.

Ниже пример смешанного запроса. Создаём заявку в JSON, а ответ запрашиваем в XML. Команда с ID 1 есть в начальных данных.

```powershell
$api = "http://localhost:8080/support-rest/api"
$ticket = @{
    title = "Check SSH"
    description = "Review the connection log"
    status = "OPEN"
    teamId = 1
} | ConvertTo-Json

Invoke-RestMethod -Method Post -Uri "$api/tickets" -ContentType "application/json" -Headers @{Accept="application/xml"} -Body $ticket
curl.exe -i -H "Accept: application/xml" "$api/tickets"
```

В ответе на второй запрос видна строка `<?xml-stylesheet ...?>`. Через ссылки в представлении XSLT открывали заявку, связанную команду и списки.
