@echo off
chcp 65001 >nul
cd /d "%~dp0"
echo === 1. Инициализация Git ===
git init -b main
git config user.name "OneUI9 Builder"
git config user.email "oneui9-builder@users.noreply.github.com"
git add .
git commit -m "One UI 9 / 8.5 Launcher for Tecno HiOS 14.5"
echo.
echo === 2. Создание репозитория и отправка на GitHub ===
gh repo create OneUI9-Launcher-Tecno --public --source=. --remote=origin --push
echo.
echo === 3. Открытие страницы релизов в браузере ===
for /f "delims=" %%i in ('gh repo view --json url -q .url') do set REPO_URL=%%i
echo Репозиторий: %REPO_URL%
echo Сборка APK (Actions): %REPO_URL%/actions
echo Готовый APK через 2-4 мин (Releases): %REPO_URL%/releases
start "" "%REPO_URL%/actions"
echo.
echo Готово! Через 2-4 минуты APK появится в разделе Releases.
pause
