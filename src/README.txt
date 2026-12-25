ПРОЕКТ: Личный трекер расходов (Expense Tracker)
Технологии: Java 17, Spring Boot 4, Spring Data JPA, PostgreSQL, Thymeleaf


ИНСТРУКЦИЯ ПО ЗАПУСКУ ПРОЕКТА

Для запуска проекта на вашем компьютере необходимо выполнить следующие шаги:

ШАГ 1. ПОДГОТОВКА БАЗЫ ДАННЫХ (PostgreSQL)
1. Установите и запустите PostgreSQL (а также pgAdmin).
2. Откройте pgAdmin, нажмите ПРАВОЙ кнопкой мыши на "Databases" -> "Create" -> "Database...".
3. В поле "Database" введите название: expense_db и нажмите "Save".
(Таблицы создадутся автоматически при первом запуске благодаря Hibernate).

ШАГ 2. НАСТРОЙКА ПОДКЛЮЧЕНИЯ К БД
Откройте файл src/main/resources/application.yaml
Проверьте блок datasource. Укажите ваш реальный порт PostgreSQL и пароль:
  datasource:
    url: jdbc:postgresql://localhost:ВАШ_ПОРТ/expense_db
    username: postgres
    password: ВАШ_ПАРОЛЬ_ОТ_БАЗЫ

ШАГ 3. НАСТРОЙКА ПОЧТЫ (Функция восстановления пароля)
В целях безопасности пароль от почты не хранится в открытом виде в коде.
Чтобы функция "Забыли пароль?" работала, вам нужно создать локальный файл конфигурации.

1. В папке src/main/resources/ создайте файл с именем: application-local.yaml
2. Вставьте в него следующий код:

spring:
  mail:
    host: smtp.mail.ru
    port: 465
    username: ваша_тестовая_почта
    password: ВАШ_ПАРОЛЬ_ДЛЯ_ВНЕШНИХ_ПРИЛОЖЕНИЙ
    properties:
      mail:
        smtp:
          auth: true
          ssl:
            enable: true

ВАЖНО: Обычный пароль от почты не подойдет!
Зайдите в настройки вашей почты (например, Mail.ru) -> Безопасность ->
Пароли для внешних приложений. Создайте новый пароль и вставьте его сюда.

ШАГ 4. ЗАПУСК
1. Запустите главный класс: ExpenseTrackerApplication.java
2. Откройте в браузере: http://localhost:8080