# Практические работы по АКС

Для четырёх работ мы выбрали одну тему — учёт заявок техподдержки. У каждой заявки есть команда, которая за неё отвечает. На этой модели показали разные способы работы с данными, добавили REST API, а затем журнал изменений и уведомления.

| Работа | Что проверить после запуска | Инструкция | Исходники |
|---|---|---|---|
| №1. Jakarta EE | Изменение из веб-формы сохраняется в PostgreSQL | [README №1](practice-1/README.md) | [Скачать ZIP №1](https://raw.githubusercontent.com/v1staZz/aks-practices/main/downloads/aks-practice-1.zip) |
| №2. Spring | Через Spring MVC можно добавить, изменить и удалить команду и заявку | [README №2](practice-2/README.md) | [Скачать ZIP №2](https://raw.githubusercontent.com/v1staZz/aks-practices/main/downloads/aks-practice-2.zip) |
| №3. REST | API принимает JSON и XML, а XML можно просмотреть как страницу через XSLT | [README №3](practice-3/README.md) | [Скачать ZIP №3](https://raw.githubusercontent.com/v1staZz/aks-practices/main/downloads/aks-practice-3.zip) |
| №4. JMS | Изменения попадают в журнал, а при закрытии заявки приходит письмо | [README №4](practice-4/README.md) | [Скачать ZIP №4](https://raw.githubusercontent.com/v1staZz/aks-practices/main/downloads/aks-practice-4.zip) |

**Порядок проверки.** Выбрать работу, скачать её ZIP и выполнять команды из папки с `pom.xml`. В каждом README указано, куда перейти после запуска, какое действие выполнить и какой результат должен появиться.

Для всех работ нужны JDK 21, Maven и PostgreSQL. Для №1, №3 и №4 также нужен полный GlassFish 7. У каждой работы своя база, поэтому её можно проверять отдельно.
