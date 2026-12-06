# Практика №2 по АКС — Spring

Во второй практике мы сделали приложение для учёта заявок техподдержки на Spring. В разделах «Заявки» и «Команды» можно смотреть записи, добавлять их, менять и удалять. Модель данных взяли из первой работы. Доступ к данным перенесли на Spring Data JPA, а обработку веб-форм — на Spring MVC. Проект собирается на Java 21 и запускается со встроенным Tomcat.

## Модель данных

Мы оставили две сущности и [SQL-скрипт](db/init.sql) из первой практики. У команды есть название и почта. У заявки — тема, описание, статус и команда. Одна команда может вести несколько заявок, поэтому внешний ключ находится в таблице заявок. Поле `ticket.team_id` ссылается на `support_team.id`. В классе [Ticket](src/main/java/ru/aks/support/data/Ticket.java) эта связь описана через `@ManyToOne`. Скрипт создаёт таблицы и добавляет по две записи в каждую.

## Слои приложения

| Слой | За что отвечает |
|---|---|
| Данные | [SupportTeam](src/main/java/ru/aks/support/data/SupportTeam.java) и [Ticket](src/main/java/ru/aks/support/data/Ticket.java) — Java-классы с JPA-аннотациями, по которым Hibernate сопоставляет объекты с таблицами. [SupportTeamRepository](src/main/java/ru/aks/support/data/SupportTeamRepository.java) и [TicketRepository](src/main/java/ru/aks/support/data/TicketRepository.java) предоставляют операции чтения и записи. Реализации этих интерфейсов создаёт Spring Data JPA. |
| Бизнес-логика | [SupportService](src/main/java/ru/aks/support/service/SupportService.java) регистрируется в Spring через `@Service`. Репозитории передаются ему через конструктор. Сервис проверяет данные и выполняет запись в пределах `@Transactional`. |
| Представление | [SupportController](src/main/java/ru/aks/support/web/SupportController.java) обрабатывает запросы через Spring MVC. При `GET` он передаёт данные в [шаблоны Thymeleaf](src/main/resources/templates). При `POST` он вызывает методы сервиса. |

Схему создаём скриптом `db/init.sql`. В [application.properties](src/main/resources/application.properties) указали `ddl-auto=validate`, чтобы Hibernate при запуске проверил соответствие сущностей существующим таблицам.

При сохранении формы браузер отправляет `POST /tickets`. Контроллер передаёт данные в `SupportService.saveTicket()`. Сервис находит заявку по ID, меняет поля и сохраняет её через репозиторий в транзакции. Контроллер отвечает `303 See Other`, и браузер открывает список через `GET /tickets`. При обновлении страницы повторяется чтение списка.

## Запуск

### 1. Создание базы

Используется PostgreSQL 16. Для проекта создаётся база `aks_support_spring`. Если PostgreSQL настроен на ручной запуск, сначала запускается его служба Windows.

В PowerShell из папки проекта выполняются команды ниже. Первая просит пароль администратора `postgres`. Пользователь `aks` уже создан в первой практике.

```powershell
$psql = "$env:ProgramFiles\PostgreSQL\16\bin\psql.exe"
& $psql -h 127.0.0.1 -U postgres -d postgres -v ON_ERROR_STOP=1 -c "CREATE DATABASE aks_support_spring OWNER aks;"
& $psql -h 127.0.0.1 -U aks -d aks_support_spring -v ON_ERROR_STOP=1 -f .\db\init.sql
```

Во второй команде подключения используем пароль `aks_demo`. База создаётся и заполняется один раз. Для чистой установки PostgreSQL перед её созданием выполняется команда от имени `postgres`.

```sql
CREATE ROLE aks LOGIN PASSWORD 'aks_demo';
```

Адрес базы, логин и пароль можно переопределить переменными `AKS_DB_URL`, `AKS_DB_USER` и `AKS_DB_PASSWORD`. Значения по умолчанию рассчитаны на локальный запуск.

### 2. Сборка и запуск Spring Boot

```powershell
mvn package
java -jar .\target\support-spring-1.0.jar
```

В журнале запуска появляется сообщение о старте Tomcat на порту 8081. Страница приложения доступна по адресу [localhost:8081](http://localhost:8081/).

## Проверка

Мы запустили приложение с PostgreSQL и проверили обе формы. Создали команду и заявку, поменяли название команды и закрыли заявку. Запрос к базе показал для новой заявки статус `CLOSED`. Посмотреть заявки вместе с названиями команд можно таким запросом.

```sql
SELECT t.id, t.title, t.status, s.name AS team
FROM ticket AS t
JOIN support_team AS s ON s.id = t.team_id
ORDER BY t.id;
```

Затем попробовали удалить команду, к которой ещё была привязана заявка. Сервис вернул сообщение о конфликте. Когда удалили заявку, получилось удалить и команду.
