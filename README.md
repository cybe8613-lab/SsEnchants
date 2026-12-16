# SsEnchants 2.0 (Purpur/Paper 1.21.11) — чистая переписанная версия

Сборка: Java 21 + Maven → `mvn clean package` → `target/SsEnchants-2.0.0.jar` в `plugins/`.
Без Maven: залей папку на GitHub, workflow соберёт джар (Actions → Artifacts).

## Энчанты
drill (бур 3x3), lightner (светлячок), stealer (грабитель, нужен Vault), telepathy (телепатия),
woodcutter (лесник), wisdom (мудрец), **autosmelt (автопереплавка, новое)**.
Все совмещаются на одном предмете (например кирка: drill + telepathy + autosmelt).

## Как пользоваться
- `/ssenchants <энчант> <ник> [кол-во]` — выдать книгу (право `ssenchants.admin`)
- `/ssenchants list`, `/ssenchants reload`
- Игрок берёт книгу курсором и кликает по предмету — энчант накладывается.
  Разные книги можно накладывать подряд на один и тот же предмет.

Все предметы, названия, описания и сообщения — в `config.yml`.
