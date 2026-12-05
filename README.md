<p align="center">
  <img src="assets/ozonclean.svg" width="96" alt="Логотип OzonClean">
</p>
<h1 align="center">OzonClean</h1>
<p align="center"><b>Убирает блок «Поблагодарите продавца» на Ozon.</b><br>Без лишних нажатий и пустого окна.</p>
<p align="center">
  <a href="https://github.com/manycms/OzonClean/releases/latest"><img alt="Последний релиз" src="https://img.shields.io/github/v/release/manycms/OzonClean?label=релиз"></a>
  <a href="https://github.com/manycms/OzonClean/releases"><img alt="Скачивания" src="https://img.shields.io/github/downloads/manycms/OzonClean/total?label=скачивания"></a>
  <a href="https://github.com/manycms/OzonClean/stargazers"><img alt="Звезды" src="https://img.shields.io/github/stars/manycms/OzonClean?label=звезды"></a>
  <img alt="Браузеры Chrome и Edge" src="https://img.shields.io/badge/браузеры-Chrome%20%7C%20Edge-4285F4">
  <a href="LICENSE"><img alt="Лицензия MIT" src="https://img.shields.io/badge/лицензия-MIT-green"></a>
</p>
<p align="center"><a href="https://github.com/manycms/OzonClean/releases/latest"><b>Скачать расширение</b></a> · <a href="#установка">Установка</a> · <a href="CHANGELOG.md">История изменений</a></p>

## Зачем OzonClean?

На сайте Ozon регулярно появляется карточка «Поблагодарите продавца». Вместо того чтобы каждый раз закрывать ее вручную, достаточно один раз установить OzonClean. Расширение автоматически скрывает распознанную карточку, не оставляя отзыв и не меняя заказ.

<p align="center"><img src="screenshots/before-redacted.webp" alt="Блок «Поблагодарите продавца» на Ozon до скрытия" width="534"></p>
<p align="center"><sub>Реальный скриншот блока до установки расширения. Изображение и название товара скрыты.</sub></p>

## Возможности

- Автоматическое скрытие карточки по точному заголовку и структуре.
- Обработка динамической загрузки и повторного появления.
- Скрытие внешних контейнеров, относящихся только к карточке, чтобы не оставалось пустое окно.
- Восстановление оболочки при появлении другого виджета.
- Работа только на HTTPS-страницах ozon.ru и его поддоменах.
- Панель управления в меню расширений: переключатель фильтра, число скрытых карточек на странице и общий локальный счетчик.
- Иконки для панели браузера и индикация числа скрытых карточек.
- Не требует регистрации, API-ключей или сторонних блокировщиков.

## Установка

1. Скачайте архив расширения `OzonClean-1.1.0-chrome.zip` в разделе [Релизы](https://github.com/manycms/OzonClean/releases/latest).
2. Распакуйте архив в постоянную папку.
3. Откройте `chrome://extensions/` в Chrome или `edge://extensions/` в Edge.
4. Включите режим разработчика, нажмите «Загрузить распакованное расширение» и выберите папку с файлом manifest.json.
5. Обновите открытую страницу Ozon.

Можно также [скачать исходники](https://github.com/manycms/OzonClean/archive/refs/heads/main.zip) и установить расширение прямо из папки `browser/`.

**Обновление:** замените файлы в папке установленного расширения, нажмите кнопку обновления OzonClean на странице расширений браузера и обновите сайт Ozon. Для возврата обычного интерфейса выключите фильтр в панели OzonClean: карточка будет восстановлена без перезагрузки. Закрепите значок OzonClean в меню расширений для быстрого доступа.

**Требования:** настольный браузер на Chromium с поддержкой Manifest V3 и распакованных расширений. Не предназначено для нативного приложения Ozon на Android или iOS. Расширение не опубликовано в Chrome Web Store.

## Конфиденциальность

Все операции выполняются локально. OzonClean не отправляет собственные сетевые запросы, не передает статистику, хранит только локальный счетчик и настройку включения, не хранит персональные данные, не выставляет оценки и не меняет заказы. Это независимый проект, не официальный продукт Ozon. Подробнее в [политике безопасности](SECURITY.md).

## Тестирование и сборка

Тесты в Chromium используют демонстрационную HTML-разметку. Работа на реальном авторизованном Ozon не проверена разработчиком; при изменении разметки сайта может потребоваться обновление.

```sh
python -m pip install -r requirements-dev.txt
python -m playwright install chromium
python tests/test-browser.py
python tests/test-shell.py
python tests/test-extension.py
python tools/build.py
```

Для системного Chromium задайте переменную `CHROMIUM_PATH`. Архив и контрольная сумма SHA-256 появятся в `dist/`. Автоматическая сборка и проверки доступны в [GitHub Actions](https://github.com/manycms/OzonClean/actions).

[История изменений](CHANGELOG.md) · [Участие в разработке](CONTRIBUTING.md) · [Безопасность](SECURITY.md) · [Лицензия MIT](LICENSE)

Если расширение оказалось полезным, поставьте звезду репозиторию.
