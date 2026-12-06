# Dota 2 Account Checker

Десктопное приложение на JavaFX с тёмной темой для быстрого анализа профилей игроков Dota 2 через OpenDota REST API. Помогает выявлять купленные, бущенные и вернувшиеся аккаунты.

## Возможности
* **Общая и недавняя статистика**: всего матчей, общий винрейт и винрейт за последние 20 игр с дельтой и цветовой индикацией.
* **Любимые герои**: топ-3 героя за всё время и топ-3 героя за последние 50 матчей с реальными названиями героев (подтягиваются из OpenDota API).
* **Анализ перерывов**: расчёт максимального перерыва между матчами (в днях и с датой окончания) + автоматический вердикт по подозрительной активности.
* **Гибкий ввод**: поддержка ссылок Dotabuff, OpenDota или прямого Steam32 ID.
* **Асинхронность и логи**: запросы выполняются в фоне без зависания интерфейса; события и ошибки пишутся в консоль и `logs/dota-checker.log` (SLF4J + Logback).

## Скачать готовое приложение (.exe)
1. Перейдите в раздел [**Releases**](https://github.com/Dmitr1811-228/dota-account-checker/releases/latest).
2. Скачайте архив `DotaAccountChecker-win-x64.zip`, распакуйте его и запустите **`DotaAccountChecker.exe`** (установка Java не требуется).

## Стек технологий
* **Java 17+** / **JavaFX 17**
* **Gson** (парсинг JSON)
* **java.net.http.HttpClient** (HTTP-запросы)
* **SLF4J + Logback** (логирование)
* **JUnit 5** (юнит-тесты)

## Сборка и запуск из исходников
```bash
git clone https://github.com/Dmitr1811-228/dota-account-checker.git
cd dota-account-checker

# Запуск тестов
mvn test

# Запуск через Maven
mvn clean javafx:run
```

Для сборки автономного Windows `.exe` (через `maven-shade-plugin` и `jpackage`, требуется JDK 17+):
```bat
build-app.bat
```
Готовое приложение появится в `dist\DotaAccountChecker\DotaAccountChecker.exe`.
