@echo off
chcp 65001 >nul
setlocal

echo [1/3] Сборка fat-JAR и запуск тестов...
call mvn clean package
if errorlevel 1 (
    echo Ошибка сборки Maven!
    exit /b 1
)

echo [2/3] Подготовка и очистка сборки dist...
if exist "dist\DotaAccountChecker" rmdir /s /q "dist\DotaAccountChecker"
if exist "target\jpackage-input" rmdir /s /q "target\jpackage-input"
mkdir "target\jpackage-input"
copy /y "target\DotaAccountChecker.jar" "target\jpackage-input\" >nul

echo [3/3] Создание standalone Windows-приложения через jpackage...
jpackage --type app-image ^
    --name DotaAccountChecker ^
    --app-version 1.0.0 ^
    --input target\jpackage-input ^
    --main-jar DotaAccountChecker.jar ^
    --main-class ru.zxc1477.dota.Launcher ^
    --dest dist

if errorlevel 1 (
    echo Ошибка jpackage!
    exit /b 1
)

echo Готово! Приложение собрано: dist\DotaAccountChecker\DotaAccountChecker.exe
endlocal
