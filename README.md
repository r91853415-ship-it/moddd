# Sonic.exe Hunt v2 (Fabric 1.20.1)

Умный Sonic.exe гонится за тобой. Цель -- убить Дракона Края.

## Что нового в v2
- ИИ учится на твоём стиле игры (профиль): сонар против скрытных, осада против бункеров,
  снос столбов, уклонение от лучников, перехват бегущих с упреждением.
- Слышит шум (копаешь/строишь), делает засады вне поля зрения, замирает, пока на него смотрят.
- Мини-игры: Кольца, Зелёное кольцо (побег), Тишина.
- Награды за временную победу (оглушение) и мини-игры: Изумруды Хаоса (7 = Супер-Соник),
  Золотые кольца, Скоростные кроссовки, Очки Эггмана, Клинок Спин-Даша, Хвосты Тейлза, Кольцо Жизни.

## Сборка
Рекомендуется через GitHub Actions (.github/workflows/build.yml) -- jar появится в Artifacts.
Локально: JDK 17 + Gradle 8.x:
    gradle wrapper --gradle-version 8.5
    ./gradlew build
Мод: build/libs/sonicexe-1.0.0.jar -> mods (нужны Fabric Loader + Fabric API 1.20.1).

## Команды (OP)
/sonicexe spawn | remove | reset
/sonicexe minigame ring|escape|silence
/sonicexe loot <1-3>

## Настройка
Константы вверху SonicExeEntity.java, SonicDirector.java и MiniGames.java.
