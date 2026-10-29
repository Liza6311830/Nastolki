-- ---------------------------------------------------------------------------
-- Приложение «Настолки» — схема базы данных (SQLite)
--
-- Схема спроектирована на неделе 2 и реализована на неделе 3 средствами Room.
-- Файл нужен, чтобы:
--   1) зафиксировать проектное решение до написания кода;
--   2) проверять DDL на настоящем движке SQLite (tools/verify_schema.py);
--   3) сверять, что Room генерирует именно эту структуру.
--
-- Требования ТЗ, которые закрывает схема:
--   * 3 основные таблицы: games, players, matches;
--   * 1 промежуточная таблица: match_player_cross_ref;
--   * связь «один-ко-многим»: games -> matches;
--   * связь «многие-ко-многим»: matches <-> players;
--   * внешние ключи с каскадным удалением.
--
-- Почему в games два поля под название: SQLite приводит регистр только для
-- латиницы (lower('Каркассон') возвращает строку без изменений), поэтому
-- поиск без учёта регистра по русским названиям делается по отдельному
-- столбцу nameLower, который заполняет приложение средствами Kotlin.
-- ---------------------------------------------------------------------------

PRAGMA foreign_keys = ON;

-- Основная сущность №1: настольная игра в коллекции пользователя.
CREATE TABLE IF NOT EXISTS `games` (
    `id`              INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    `name`            TEXT    NOT NULL,          -- название как ввёл пользователь
    `nameLower`       TEXT    NOT NULL,          -- название в нижнем регистре, для поиска
    `genre`           TEXT    NOT NULL,          -- Стратегия, Кооператив, Семейная, ...
    `description`     TEXT    NOT NULL,
    `minPlayers`      INTEGER NOT NULL,
    `maxPlayers`      INTEGER NOT NULL,
    `durationMinutes` INTEGER NOT NULL,          -- средняя длительность партии
    `difficulty`      TEXT    NOT NULL,          -- Легкая, Средняя, Сложная, Эксперт
    `imageResName`    TEXT,                      -- имя ресурса обложки, может быть NULL
    `createdAt`       INTEGER NOT NULL           -- дата добавления, millis
);

-- Основная сущность №2: игрок. Ровно один игрок помечен как владелец
-- приложения (isCurrentUser = 1) — вокруг него считается личная статистика.
CREATE TABLE IF NOT EXISTS `players` (
    `id`            INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    `name`          TEXT    NOT NULL,
    `isCurrentUser` INTEGER NOT NULL             -- 0/1, логический флаг
);

-- Основная сущность №3: партия. Связь «один-ко-многим»: одна игра -> много
-- партий. При удалении игры её партии удаляются каскадом.
CREATE TABLE IF NOT EXISTS `matches` (
    `id`              INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
    `gameId`          INTEGER NOT NULL,
    `dateMillis`      INTEGER NOT NULL,
    `durationMinutes` INTEGER NOT NULL,
    `notes`           TEXT    NOT NULL,
    FOREIGN KEY (`gameId`) REFERENCES `games` (`id`)
        ON UPDATE NO ACTION ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS `index_matches_gameId`
    ON `matches` (`gameId`);

-- Промежуточная таблица: связь «многие-ко-многим» между партиями и игроками.
-- Кроме самой связи хранит её атрибуты: набранные очки и признак победителя.
CREATE TABLE IF NOT EXISTS `match_player_cross_ref` (
    `matchId`  INTEGER NOT NULL,
    `playerId` INTEGER NOT NULL,
    `score`    INTEGER NOT NULL,
    `isWinner` INTEGER NOT NULL,
    PRIMARY KEY (`matchId`, `playerId`),
    FOREIGN KEY (`matchId`) REFERENCES `matches` (`id`)
        ON UPDATE NO ACTION ON DELETE CASCADE,
    FOREIGN KEY (`playerId`) REFERENCES `players` (`id`)
        ON UPDATE NO ACTION ON DELETE CASCADE
);

CREATE INDEX IF NOT EXISTS `index_match_player_cross_ref_matchId`
    ON `match_player_cross_ref` (`matchId`);

CREATE INDEX IF NOT EXISTS `index_match_player_cross_ref_playerId`
    ON `match_player_cross_ref` (`playerId`);
