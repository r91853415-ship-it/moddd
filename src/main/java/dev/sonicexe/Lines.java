package dev.sonicexe;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;

/** Реплики Sonic.exe в чате. */
public final class Lines {
    private Lines() {}
    private static final java.util.Random R = new java.util.Random();

    public static final String[] SEE     = {"Я вижу тебя...", "Не убежишь.", "Нашёл.", "Беги, если хочешь."};
    public static final String[] DASH    = {"Слишком медленно!", "Поймай меня, если сможешь.", "Быстрее! Быстрее!"};
    public static final String[] DARK    = {"Свет... гаснет.", "Тебе страшно в темноте?", "Закрой глаза."};
    public static final String[] RAGE    = {"ХВАТИТ ИГРАТЬ!", "Я ТЕБЯ УНИЧТОЖУ!", "ТЫ МНЕ НАДОЕЛ!"};
    public static final String[] GLITCH  = {"Я за твоей спиной.", "Оглянись.", "Не туда смотришь."};
    public static final String[] LOST    = {"Думал, спрятался?", "Я чувствую тебя.", "От меня не спрятаться."};
    public static final String[] HIT     = {"Больно?", "Это только начало.", "Ещё разок?"};
    public static final String[] WEAK    = {"Ты уже почти мёртв...", "Я слышу, как бьётся твоё сердце.", "Сдавайся."};
    public static final String[] STAGGER = {"Это ещё не конец...", "Я вернусь!"};
    public static final String[] BACK    = {"Я вернулся.", "Скучал по мне?"};
    public static final String[] SONAR   = {"Я слышу твоё сердце.", "Тише? Не поможет.", "Твой страх так громок..."};
    public static final String[] SIEGE   = {"Стены тебя не спасут.", "Какая милая норка."};
    public static final String[] AERIAL  = {"Высоко забрался? Падай.", "Столбик? Как мило."};
    public static final String[] DODGE   = {"Мимо.", "Стрелы? Серьёзно?", "Я быстрее."};
    public static final String[] NOISE   = {"Слышу, как ты строишь...", "Шумишь. Я иду.", "Тук-тук."};
    public static final String[] WATCH   = {"...", "Не моргай."};
    public static final String[] MG_RING = {"Сыграем? Собери все кольца, пока я не поймал тебя.", "Кольца... Успеешь собрать — получишь награду."};
    public static final String[] MG_ESC  = {"Зелёное кольцо — твой единственный шанс. Беги.", "Доберёшься до портала — я отпущу тебя. Может быть."};
    public static final String[] MG_SIL  = {"Тихо. Ни звука. Я слушаю...", "Одно движение — и я тебя найду."};
    public static final String[] MG_FAIL = {"Слишком медленно!", "Ты проиграл.", "Я предупреждал."};
    public static final String[] MG_WIN  = {"Хм... неплохо. Держи.", "Ты меня раздражаешь. Забирай."};

    public static String pick(String[] a) { return a[R.nextInt(a.length)]; }

    public static void speak(PlayerEntity p, String line) {
        p.sendMessage(Text.literal("\u00a74<Sonic.exe> \u00a7c" + line), false);
    }
}
