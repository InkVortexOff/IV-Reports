# IV-Reports

[![Paper](https://img.shields.io/badge/Paper-1.16-2f6fb3?style=flat-square)](https://papermc.io/)
![Minecraft](https://img.shields.io/badge/Minecraft-1.16-3fa34d?style=flat-square)
![Java](https://img.shields.io/badge/Java-8-orange?style=flat-square)
![Version](https://img.shields.io/badge/version-1.0.0-blue?style=flat-square)

Жалобы на игроков, очередь модерации и статистика наказаний

[Скачать последний релиз](https://github.com/InkVortexOff/IV-Reports/releases/latest) · [Все релизы](https://github.com/InkVortexOff/IV-Reports/releases) · [Сообщить о проблеме](https://github.com/InkVortexOff/IV-Reports/issues)

## Возможности

- **Жалобы на игроков, очередь модерации и статистика наказаний**
- Команда `/report` — Пожаловаться на игрока
- Команда `/reports` — Очередь жалоб для модераторов
- Команда `/reportadmin` — Управление IV-Reports
- Гибкая конфигурация (`config.yml`): разделы `settings`, `database`, `messages`.

## Команды

| Команда | Описание |
| --- | --- |
| `/report` | Пожаловаться на игрока · `/report <ник> <причина>` |
| `/reports` | Очередь жалоб для модераторов · `/reports [статус|игрок|help]` |
| `/reportadmin` | Управление IV-Reports · `/reportadmin <reload|purge|stats>` |

## Права

| Право | Назначение |
| --- | --- |
| `ivreports.use` | Отправлять жалобы |
| `ivreports.staff` | Просматривать очередь жалоб |
| `ivreports.manage` | Рассматривать, отклонять и закрывать жалобы |
| `ivreports.admin` | Полный доступ к управлению плагином |
| `ivreports.bypass.cooldown` | Не ограничивать частоту жалоб |

## Установка

1. Скачайте `IV-Reports-1.0.0.jar` со страницы релизов.
2. Положите jar в папку `plugins/` сервера Paper.
3. Запустите сервер — конфигурация появится в `plugins/IV-Reports/config.yml`.

## Сборка из исходников

```bash
mvn clean package
```

## Автор

Разработано студией **InkVortexOff**.

## Лицензия

MIT — см. файл [LICENSE](LICENSE).
