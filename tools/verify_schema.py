#!/usr/bin/env python3
"""
Проверка схемы базы данных приложения «Настолки» на настоящем движке SQLite.

Скрипт запускается без Android: он берёт DDL из tools/schema.sql, создаёт базу
в памяти, наполняет её тестовыми данными и проверяет, что:

  1. схема применяется без ошибок;
  2. есть 3 основные таблицы и 1 промежуточная (требование ТЗ);
  3. у всех связей объявлены внешние ключи с каскадным удалением;
  4. созданы индексы под join'ы и фильтры;
  5. работает связь «один-ко-многим» (игра → партии);
  6. работает связь «многие-ко-многим» (партии ↔ игроки);
  7. каскадное удаление чистит зависимые строки;
  8. SQL-запросы, которые использует приложение (DAO), синтаксически верны
     и возвращают ожидаемые числа.

Запуск:  python3 tools/verify_schema.py
Код возврата 0 — все проверки пройдены.
"""

import os
import sqlite3
import sys

SCHEMA = os.path.join(os.path.dirname(os.path.abspath(__file__)), "schema.sql")

DAY = 24 * 60 * 60 * 1000
NOW = 1_700_000_000_000
OWNER = 1  # id игрока-владельца приложения

# --- SQL-запросы приложения (совпадают с текстом в DAO) ----------------------

Q_GAME_LIST = """
SELECT g.id AS id, g.name AS name, g.genre AS genre,
       g.minPlayers AS minPlayers, g.maxPlayers AS maxPlayers,
       g.imageResName AS imageResName,
       COUNT(DISTINCT m.id) AS matchesCount,
       COALESCE(SUM(CASE WHEN cr.isWinner = 1 AND cr.playerId = :currentUserId
                         THEN 1 ELSE 0 END), 0) AS winsCount
FROM games g
LEFT JOIN matches m ON m.gameId = g.id
LEFT JOIN match_player_cross_ref cr ON cr.matchId = m.id
WHERE (:query = '' OR g.nameLower LIKE '%' || :query || '%')
  AND (:genreFilter = '' OR g.genre = :genreFilter)
  AND (:difficultyFilter = '' OR g.difficulty = :difficultyFilter)
GROUP BY g.id
ORDER BY
  CASE WHEN :sortColumn = 'name' THEN g.name END ASC,
  CASE WHEN :sortColumn = 'recent' THEN g.createdAt END DESC,
  CASE WHEN :sortColumn = 'matches' THEN matchesCount END DESC,
  g.name ASC
"""

Q_SUMMARY = """
SELECT
  (SELECT COUNT(*) FROM games) AS gamesCount,
  (SELECT COUNT(*) FROM matches) AS matchesCount,
  (SELECT COUNT(*) FROM match_player_cross_ref
     WHERE isWinner = 1 AND playerId = :currentUserId) AS winsCount
"""

Q_GAME_STATS = """
SELECT
  COUNT(DISTINCT m.id) AS matchesPlayed,
  COALESCE(SUM(CASE WHEN cr.isWinner = 1 AND cr.playerId = :currentUserId
                    THEN 1 ELSE 0 END), 0) AS wins,
  COALESCE(SUM(CASE WHEN cr.isWinner = 0 AND cr.playerId = :currentUserId
                    THEN 1 ELSE 0 END), 0) AS losses,
  MAX(CASE WHEN cr.playerId = :currentUserId THEN cr.score END) AS bestScore
FROM matches m
LEFT JOIN match_player_cross_ref cr ON cr.matchId = m.id
WHERE m.gameId = :gameId
"""

Q_MATCH_LIST = """
SELECT m.id AS matchId, m.dateMillis AS dateMillis,
       m.durationMinutes AS durationMinutes,
       g.id AS gameId, g.name AS gameName,
       (SELECT COUNT(*) FROM match_player_cross_ref cr
          WHERE cr.matchId = m.id) AS playersCount,
       (SELECT p.name FROM match_player_cross_ref cr
          JOIN players p ON p.id = cr.playerId
          WHERE cr.matchId = m.id AND cr.isWinner = 1 LIMIT 1) AS winnerName
FROM matches m
JOIN games g ON g.id = m.gameId
ORDER BY m.dateMillis DESC
"""

Q_PARTICIPANTS = """
SELECT cr.playerId AS playerId, p.name AS playerName,
       cr.score AS score, cr.isWinner AS isWinner
FROM match_player_cross_ref cr
JOIN players p ON p.id = cr.playerId
WHERE cr.matchId = :matchId
ORDER BY cr.isWinner DESC, cr.score DESC
"""

Q_PERSONAL_RESULTS = """
SELECT
  COALESCE(SUM(CASE WHEN cr.isWinner = 1 THEN 1 ELSE 0 END), 0) AS wins,
  COALESCE(SUM(CASE WHEN cr.isWinner = 0 AND EXISTS (
      SELECT 1 FROM match_player_cross_ref w
        WHERE w.matchId = cr.matchId AND w.isWinner = 1) THEN 1 ELSE 0 END), 0) AS losses,
  COALESCE(SUM(CASE WHEN NOT EXISTS (
      SELECT 1 FROM match_player_cross_ref w
        WHERE w.matchId = cr.matchId AND w.isWinner = 1) THEN 1 ELSE 0 END), 0) AS withoutWinner
FROM match_player_cross_ref cr
WHERE cr.playerId = :currentUserId
"""

Q_MATCHES_PER_GAME = """
SELECT g.name AS label, COUNT(m.id) AS value
FROM games g
JOIN matches m ON m.gameId = g.id
GROUP BY g.id
ORDER BY value DESC, g.name ASC
LIMIT :limit
"""

Q_MATCHES_WITHOUT_WINNER = """
SELECT COUNT(*) FROM matches m
WHERE NOT EXISTS (SELECT 1 FROM match_player_cross_ref cr
                    WHERE cr.matchId = m.id AND cr.isWinner = 1)
"""

Q_AVERAGE_DURATION = "SELECT AVG(durationMinutes) FROM matches"

Q_RATING_ROWS = """
SELECT cr.matchId AS matchId, cr.playerId AS playerId, p.name AS playerName,
       cr.score AS score, cr.isWinner AS isWinner, m.dateMillis AS dateMillis
FROM match_player_cross_ref cr
JOIN matches m ON m.id = cr.matchId
JOIN players p ON p.id = cr.playerId
ORDER BY m.dateMillis ASC, cr.matchId ASC
"""

# --- Инфраструктура проверок -------------------------------------------------

PASSED, FAILED = [], []


def check(title, condition, detail=""):
    (PASSED if condition else FAILED).append(title)
    mark = "OK  " if condition else "FAIL"
    print(f"  [{mark}] {title}" + (f" — {detail}" if detail and not condition else ""))


def connect():
    db = sqlite3.connect(":memory:")
    db.row_factory = sqlite3.Row
    with open(SCHEMA, encoding="utf-8") as f:
        db.executescript(f.read())
    db.execute("PRAGMA foreign_keys = ON")
    return db


def seed(db):
    players = [("Ярослав", 1), ("Аня", 0), ("Миша", 0), ("Вадим", 0)]
    db.executemany("INSERT INTO players (name, isCurrentUser) VALUES (?, ?)", players)

    games = [
        ("Каркассон", "Стратегия", "Плитки и города.", 2, 5, 45, "Средняя", "cover_carcassonne", NOW - 30 * DAY),
        ("Первая помощь", "Кооператив", "Сценарии первой помощи.", 2, 4, 70, "Легкая", "cover_first_aid", NOW - 20 * DAY),
        ("Крылья", "Семейная", "Птицы в заповеднике.", 1, 5, 60, "Средняя", "cover_wingspan", NOW - 10 * DAY),
    ]
    db.executemany(
        "INSERT INTO games (name, nameLower, genre, description, minPlayers, maxPlayers,"
        " durationMinutes, difficulty, imageResName, createdAt)"
        " VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
        [(g[0], g[0].lower()) + g[1:] for g in games])

    # (gameId, дней назад, длительность, [(playerId, очки, победитель)])
    matches = [
        (1, 4, 55, [(1, 124, 1), (2, 98, 0), (3, 76, 0)]),
        (1, 11, 40, [(2, 115, 1), (1, 112, 0), (4, 82, 0)]),
        (1, 20, 50, [(1, 130, 1), (3, 90, 0)]),
        (2, 6, 70, [(1, 0, 0), (2, 0, 0), (3, 0, 0), (4, 0, 0)]),  # кооп, без победителя
    ]
    for game_id, days_ago, duration, participants in matches:
        cur = db.execute(
            "INSERT INTO matches (gameId, dateMillis, durationMinutes, notes)"
            " VALUES (?, ?, ?, '')", (game_id, NOW - days_ago * DAY, duration))
        match_id = cur.lastrowid
        db.executemany(
            "INSERT INTO match_player_cross_ref (matchId, playerId, score, isWinner)"
            " VALUES (?, ?, ?, ?)",
            [(match_id, pid, score, win) for pid, score, win in participants])
    db.commit()


def table_names(db):
    rows = db.execute(
        "SELECT name FROM sqlite_master WHERE type = 'table'"
        " AND name NOT LIKE 'sqlite_%'").fetchall()
    return {r["name"] for r in rows}


def main():
    print("Проверка схемы базы данных «Настолки»\n")

    print("1. Структура")
    db = connect()
    tables = table_names(db)
    check("схема применяется без ошибок", True)
    for t in ("games", "players", "matches", "match_player_cross_ref"):
        check(f"таблица {t} создана", t in tables)
    check("основных таблиц не меньше 3", len(tables & {"games", "players", "matches"}) == 3)
    check("есть промежуточная таблица", "match_player_cross_ref" in tables)

    print("\n2. Столбцы")
    expected_columns = {
        "games": {"id", "name", "genre", "description", "minPlayers", "maxPlayers",
                  "durationMinutes", "difficulty", "imageResName", "createdAt",
                  "nameLower"},
        "players": {"id", "name", "isCurrentUser"},
        "matches": {"id", "gameId", "dateMillis", "durationMinutes", "notes"},
        "match_player_cross_ref": {"matchId", "playerId", "score", "isWinner"},
    }
    for table, columns in expected_columns.items():
        actual = {r["name"] for r in db.execute(f"PRAGMA table_info({table})")}
        check(f"{table}: состав столбцов", actual == columns, f"лишние/недостающие: {actual ^ columns}")

    print("\n3. Внешние ключи и каскады")
    fk_matches = db.execute("PRAGMA foreign_key_list(matches)").fetchall()
    check("matches.gameId ссылается на games",
          any(r["table"] == "games" and r["from"] == "gameId" for r in fk_matches))
    check("удаление игры каскадно удаляет партии",
          all(r["on_delete"] == "CASCADE" for r in fk_matches))
    fk_cross = db.execute("PRAGMA foreign_key_list(match_player_cross_ref)").fetchall()
    check("промежуточная таблица ссылается на matches и players",
          {r["table"] for r in fk_cross} == {"matches", "players"})
    check("оба внешних ключа промежуточной таблицы каскадные",
          all(r["on_delete"] == "CASCADE" for r in fk_cross))
    pk_cross = [r["name"] for r in db.execute("PRAGMA table_info(match_player_cross_ref)") if r["pk"]]
    check("составной первичный ключ (matchId, playerId)", set(pk_cross) == {"matchId", "playerId"})

    print("\n4. Индексы")
    indexes = {r["name"] for r in db.execute(
        "SELECT name FROM sqlite_master WHERE type = 'index' AND name NOT LIKE 'sqlite_%'")}
    for idx in ("index_matches_gameId", "index_match_player_cross_ref_matchId",
                "index_match_player_cross_ref_playerId"):
        check(f"индекс {idx}", idx in indexes)

    print("\n5. Данные и связи")
    seed(db)
    check("одна игра — много партий (1:M)",
          db.execute("SELECT COUNT(*) FROM matches WHERE gameId = 1").fetchone()[0] == 3)
    check("одна партия — много игроков (M:M, сторона партии)",
          db.execute("SELECT COUNT(*) FROM match_player_cross_ref WHERE matchId = 1").fetchone()[0] == 3)
    check("один игрок — много партий (M:M, сторона игрока)",
          db.execute("SELECT COUNT(*) FROM match_player_cross_ref WHERE playerId = 1").fetchone()[0] == 4)
    try:
        db.execute("INSERT INTO matches (gameId, dateMillis, durationMinutes, notes)"
                   " VALUES (999, 0, 10, '')")
        ok = False
    except sqlite3.IntegrityError:
        ok = True
    check("партию нельзя привязать к несуществующей игре", ok)

    print("\n6. Каскадное удаление")
    db.execute("DELETE FROM games WHERE id = 1")
    check("партии удалённой игры удалены",
          db.execute("SELECT COUNT(*) FROM matches WHERE gameId = 1").fetchone()[0] == 0)
    check("связи участников этих партий удалены",
          db.execute("SELECT COUNT(*) FROM match_player_cross_ref cr"
                     " LEFT JOIN matches m ON m.id = cr.matchId"
                     " WHERE m.id IS NULL").fetchone()[0] == 0)
    db.execute("DELETE FROM players WHERE id = 2")
    check("удаление игрока не удаляет партии",
          db.execute("SELECT COUNT(*) FROM matches").fetchone()[0] == 1)

    print("\n7. Запросы приложения")
    db = connect()
    seed(db)

    rows = db.execute(Q_GAME_LIST, {"currentUserId": OWNER, "query": "", "genreFilter": "",
                                    "difficultyFilter": "", "sortColumn": "name"}).fetchall()
    check("список игр возвращает все игры", len(rows) == 3)
    carcassonne = next(r for r in rows if r["name"] == "Каркассон")
    check("число партий не задваивается из-за участников (COUNT DISTINCT)",
          carcassonne["matchesCount"] == 3, f"получено {carcassonne['matchesCount']}, ожидалось 3")
    check("победы владельца по игре считаются верно",
          carcassonne["winsCount"] == 2, f"получено {carcassonne['winsCount']}")
    wingspan = next(r for r in rows if r["name"] == "Крылья")
    check("игра без партий: 0 партий и 0 побед",
          (wingspan["matchesCount"], wingspan["winsCount"]) == (0, 0))

    found = db.execute(Q_GAME_LIST, {"currentUserId": OWNER, "query": "карк", "genreFilter": "",
                                     "difficultyFilter": "", "sortColumn": "name"}).fetchall()
    check("поиск по части названия без учёта регистра (кириллица)",
          len(found) == 1 and found[0]["name"] == "Каркассон")
    two_filters = db.execute(Q_GAME_LIST, {"currentUserId": OWNER, "query": "",
                                           "genreFilter": "Стратегия",
                                           "difficultyFilter": "Средняя",
                                           "sortColumn": "name"}).fetchall()
    check("два фильтра работают одновременно",
          len(two_filters) == 1 and two_filters[0]["name"] == "Каркассон")
    empty = db.execute(Q_GAME_LIST, {"currentUserId": OWNER, "query": "", "genreFilter": "Стратегия",
                                     "difficultyFilter": "Легкая", "sortColumn": "name"}).fetchall()
    check("несовместимые фильтры дают пустой результат", len(empty) == 0)
    by_matches = db.execute(Q_GAME_LIST, {"currentUserId": OWNER, "query": "", "genreFilter": "",
                                          "difficultyFilter": "", "sortColumn": "matches"}).fetchall()
    check("сортировка по числу партий", by_matches[0]["name"] == "Каркассон")
    by_recent = db.execute(Q_GAME_LIST, {"currentUserId": OWNER, "query": "", "genreFilter": "",
                                         "difficultyFilter": "", "sortColumn": "recent"}).fetchall()
    check("сортировка по дате добавления", by_recent[0]["name"] == "Крылья")

    summary = db.execute(Q_SUMMARY, {"currentUserId": OWNER}).fetchone()
    check("сводка по коллекции: 3 игры, 4 партии, 2 победы",
          (summary["gamesCount"], summary["matchesCount"], summary["winsCount"]) == (3, 4, 2),
          f"получено {tuple(summary)}")

    stats = db.execute(Q_GAME_STATS, {"currentUserId": OWNER, "gameId": 1}).fetchone()
    check("статистика по игре: 3 партии, 2 победы, 1 поражение, лучший счёт 130",
          (stats["matchesPlayed"], stats["wins"], stats["losses"], stats["bestScore"]) == (3, 2, 1, 130),
          f"получено {tuple(stats)}")

    matches = db.execute(Q_MATCH_LIST).fetchall()
    check("список партий отсортирован от новых к старым",
          [r["matchId"] for r in matches] == [1, 4, 2, 3])
    check("в списке партий есть название игры и число участников",
          matches[0]["gameName"] == "Каркассон" and matches[0]["playersCount"] == 3)
    coop = next(r for r in matches if r["matchId"] == 4)
    check("у кооперативной партии победитель пустой", coop["winnerName"] is None)
    check("у обычной партии победитель определён", matches[0]["winnerName"] == "Ярослав")

    participants = db.execute(Q_PARTICIPANTS, {"matchId": 1}).fetchall()
    check("участники партии: победитель первым, затем по убыванию очков",
          [(r["playerName"], r["score"], r["isWinner"]) for r in participants]
          == [("Ярослав", 124, 1), ("Аня", 98, 0), ("Миша", 76, 0)],
          f"получено {[tuple(r) for r in participants]}")

    personal = db.execute(Q_PERSONAL_RESULTS, {"currentUserId": OWNER}).fetchone()
    check("личные результаты: 2 победы, 1 поражение, 1 партия без победителя",
          (personal["wins"], personal["losses"], personal["withoutWinner"]) == (2, 1, 1),
          f"получено {tuple(personal)}")
    per_game = db.execute(Q_MATCHES_PER_GAME, {"limit": 5}).fetchall()
    check("партии по играм для диаграммы",
          [(r["label"], r["value"]) for r in per_game] == [("Каркассон", 3), ("Первая помощь", 1)])
    check("партий без победителя: 1",
          db.execute(Q_MATCHES_WITHOUT_WINNER).fetchone()[0] == 1)
    check("средняя длительность партии считается",
          abs(db.execute(Q_AVERAGE_DURATION).fetchone()[0] - 53.75) < 0.01)
    rating_rows = db.execute(Q_RATING_ROWS).fetchall()
    check("выборка для рейтинга: 12 участий, от старых к новым",
          len(rating_rows) == 12 and rating_rows[0]["matchId"] == 3)

    print(f"\nИтого: пройдено {len(PASSED)}, провалено {len(FAILED)}")
    if FAILED:
        print("Провалены проверки:")
        for t in FAILED:
            print(f"  - {t}")
    return 1 if FAILED else 0


if __name__ == "__main__":
    sys.exit(main())
