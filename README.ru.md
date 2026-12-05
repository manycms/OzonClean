<p align="center"><img src="assets/ozonclean.svg" width="96" alt="Логотип OzonClean"></p>
<h1 align="center">OzonClean</h1>
<p align="center"><b>Убирает блок «Поблагодарите продавца» на Ozon.</b><br>Без пустого окна и лишних нажатий.</p>
<p align="center">
  <img alt="Версия" src="https://img.shields.io/badge/version-1.0.1-blue">
  <a href="https://github.com/manycms/OzonClean/stargazers"><img alt="Stars" src="https://img.shields.io/github/stars/manycms/OzonClean"></a>
  <img alt="Manifest V3" src="https://img.shields.io/badge/Manifest-V3-blue">
  <img alt="Chrome и Edge" src="https://img.shields.io/badge/browser-Chrome%20%7C%20Edge-4285F4">
  <a href="LICENSE"><img alt="MIT" src="https://img.shields.io/badge/license-MIT-green"></a>
</p>
<p align="center"><a href="https://github.com/manycms/OzonClean/archive/refs/heads/main.zip"><b>Скачать исходники</b></a> · <a href="#установка">Установка</a> · <a href="README.md">English</a></p>

## Зачем OzonClean?

На Ozon регулярно появляется карточка «Поблагодарите продавца». Вместо того чтобы каждый раз закрывать ее вручную, достаточно установить расширение. Оно скрывает распознанную карточку, не оставляя отзыв и не меняя заказ.

## Возможности

- Распознавание точного заголовка и структуры карточки.
- Обработка динамической загрузки и повторного появления.
- Скрытие внешних контейнеров, относящихся только к карточке.
- Восстановление оболочки при появлении другого виджета.
- Работа только на HTTPS-страницах ozon.ru и его поддоменах.

## Установка

1. Скачайте [архив исходников](https://github.com/manycms/OzonClean/archive/refs/heads/main.zip) или готовый архив из [Releases](https://github.com/manycms/OzonClean/releases), если опубликован релиз.
2. Распакуйте в постоянную папку. В архиве исходников найдите папку browser/.
3. Откройте `chrome://extensions/` или `edge://extensions/`. Включите режим разработчика и нажмите «Загрузить распакованное расширение».
4. Выберите папку с manifest.json и обновите страницу Ozon.

Сборка, регистрация, API-ключи и дополнительные настройки не нужны. Для обновления замените файлы, перезагрузите расширение и обновите сайт. Для возврата обычного интерфейса отключите или удалите расширение и обновите сайт.

**Требования:** настольный Chromium-браузер с поддержкой Manifest V3 и распакованных расширений. Не предназначено для нативного приложения Ozon на Android/iOS. Не опубликовано в Chrome Web Store.

## Конфиденциальность

Все операции выполняются локально. OzonClean не отправляет сетевые запросы, не собирает статистику, не хранит персональные данные, не выставляет оценки и не меняет заказы. Это независимый проект, не официальный продукт Ozon. Подробнее в [SECURITY.md](SECURITY.md).

## Тестирование и сборка

Тесты в Chromium используют синтетическую разметку. Работа на реальном авторизованном Ozon не проверена разработчиком; при изменении разметки может потребоваться обновление.

```sh
python -m pip install -r requirements-dev.txt
python -m playwright install chromium
python tests/test-browser.py
python tests/test-shell.py
python tools/build.py
```

Для системного Chromium задайте переменную CHROMIUM_PATH. Архив и контрольная сумма SHA-256 появятся в dist/.

[История изменений](CHANGELOG.md) · [Участие в разработке](CONTRIBUTING.md) · [Безопасность](SECURITY.md) · [MIT](LICENSE)

Если расширение оказалось полезным, поставьте звезду репозиторию.
