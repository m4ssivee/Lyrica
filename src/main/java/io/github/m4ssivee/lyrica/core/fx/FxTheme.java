package io.github.m4ssivee.lyrica.core.fx;

import io.github.m4ssivee.lyrica.core.Lang;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

public enum FxTheme {
    LOVE,
    FIRE,
    RAIN,
    STARS,
    SNOW,
    NIGHT,
    MONEY,
    MUSIC,
    LIGHTNING,
    FLOWERS;

    private static final Locale TR = Locale.forLanguageTag("tr");
    private static final Map<String, FxTheme> ENGLISH = new HashMap<>();
    private static final Map<String, FxTheme> TURKISH = new HashMap<>();
    private static final Map<String, FxTheme> STEMS = new HashMap<>();
    private static final Set<String> BLOCKED = Set.of("alevi", "alevilik");
    private static final String ENDING = "((lar|ler)?(ımız|imiz|umuz|ümüz|ım|im|um|üm|ın|in|un|ün|sı|si|su|sü|ı|i|u|ü|m|n)?(yla|yle|dan|den|tan|ten|nda|nde|da|de|ta|te|ya|ye|yı|yi|yu|yü|la|le|a|e)?)";
    private static final Pattern LONG_ENDING = Pattern.compile(
        "((lar|ler)?(ımız|imiz|umuz|ümüz|ım|im|um|üm|ın|in|un|ün|sı|si|su|sü|ı|i|u|ü|m|n)?(yla|yle|dan|den|tan|ten|nda|nde|da|de|ta|te|ya|ye|yı|yi|yu|yü|la|le|a|e)?)"
    );
    private static final Pattern SHORT_ENDING = Pattern.compile("(lar|ler)?");
    private static final String BACK = "aıou";
    private static final String VOWELS = "aıoueiöü";

    private static void english(FxTheme t, String... words) {
        for (String w : words) {
            ENGLISH.put(w, t);
        }
    }

    private static void turkish(FxTheme t, String... stems) {
        for (String s : stems) {
            TURKISH.put(s, t);
            STEMS.put(s, t);
        }
    }

    public static FxTheme of(String word) {
        FxTheme t = of(word, false);
        if (t == null && word != null && hasTurkishLetter(word)) {
            t = of(word, true);
        }

        return t;
    }

    public static FxTheme of(String word, boolean turkishLine) {
        String w = trim(word);
        int apostrophe = indexOfApostrophe(w);
        if (apostrophe >= 0) {
            w = trim(w.substring(0, apostrophe));
        }

        if (w.isEmpty()) {
            return null;
        } else {
            String root = w.toLowerCase(Locale.ROOT).replace("̇", "");
            String turkish = w.toLowerCase(TR);
            if (turkishLine) {
                FxTheme t = matchTurkish(turkish);
                return t != null ? t : matchTurkish(root);
            } else {
                FxTheme t = ENGLISH.get(root);
                return t != null ? t : ENGLISH.get(turkish);
            }
        }
    }

    private static boolean hasTurkishLetter(String w) {
        return Lang.hasTurkishLetter(w);
    }

    private static FxTheme matchTurkish(String w) {
        if (BLOCKED.contains(w)) {
            return null;
        }

        FxTheme t = TURKISH.get(w);
        if (t != null) {
            return t;
        }

        for (int cut = w.length() - 1; cut >= 2; cut--) {
            String stem = w.substring(0, cut);
            t = STEMS.get(stem);
            if (t != null) {
                String ending = w.substring(cut);
                boolean shortStem = stem.length() <= 3 && !stem.equals("aşk");
                Pattern p = shortStem ? SHORT_ENDING : LONG_ENDING;
                if (p.matcher(ending).matches() && harmonious(stem, ending)) {
                    return t;
                }
            }
        }

        return null;
    }

    public static boolean turkishLine(String[] words) {
        return Lang.turkishLine(words);
    }

    private static boolean harmonious(String stem, String ending) {
        if (!stem.equals("kalp") && !stem.equals("kalb")) {
            int last = lastVowel(stem, true);
            int first = lastVowel(ending, false);
            return last >= 0 && first >= 0 ? "aıou".indexOf(stem.charAt(last)) >= 0 == "aıou".indexOf(ending.charAt(first)) >= 0 : true;
        } else {
            return true;
        }
    }

    private static int lastVowel(String w, boolean fromEnd) {
        if (fromEnd) {
            for (int i = w.length() - 1; i >= 0; i--) {
                if ("aıoueiöü".indexOf(w.charAt(i)) >= 0) {
                    return i;
                }
            }
        } else {
            for (int i = 0; i < w.length(); i++) {
                if ("aıoueiöü".indexOf(w.charAt(i)) >= 0) {
                    return i;
                }
            }
        }

        return -1;
    }

    private static int indexOfApostrophe(String w) {
        for (int i = 0; i < w.length(); i++) {
            char c = w.charAt(i);
            if (c == '\'' || c == 8217 || c == 8216 || c == '`' || c == 180) {
                return i;
            }
        }

        return -1;
    }

    private static String trim(String word) {
        if (word == null) {
            return "";
        }

        int s = 0;
        int e = word.length();

        while (s < e && !Character.isLetter(word.charAt(s))) {
            s++;
        }

        while (e > s && !Character.isLetter(word.charAt(e - 1))) {
            e--;
        }

        return word.substring(s, e);
    }

    public static int firstThemed(String[] words, int themeMask) {
        if (words == null) {
            return -1;
        }

        boolean turkish = turkishLine(words);

        for (int i = 0; i < words.length; i++) {
            FxTheme t = of(words[i], turkish);
            if (t != null && (themeMask & 1 << t.ordinal()) != 0) {
                return i;
            }
        }

        return -1;
    }

    static {
        english(LOVE, "love", "loved", "loving", "lover", "lovers", "heart", "hearts");
        english(FIRE, "fire", "fires", "flame", "flames", "burning", "burn", "burns", "blaze");
        english(RAIN, "rain", "rains", "raining", "rainy", "raindrop", "raindrops");
        english(STARS, "star", "stars", "starlight", "stardust", "starry");
        english(SNOW, "snow", "snowing", "snowy", "snowflake", "snowflakes");
        english(NIGHT, "night", "nights", "midnight", "nighttime", "nightfall");
        english(MONEY, "money", "cash", "dollar", "dollars");
        english(MUSIC, "music", "song", "songs", "melody");
        english(LIGHTNING, "lightning", "thunder", "thunderstorm", "thunderbolt");
        english(FLOWERS, "flower", "flowers", "petal", "petals", "bloom", "blooming", "blossom", "roses", "daisy", "tulip");
        turkish(LOVE, "aşk", "sevgi", "kalp", "kalb", "sevda");
        turkish(FIRE, "ateş", "alev", "yangın");
        turkish(RAIN, "yağmur");
        turkish(STARS, "yıldız");
        turkish(SNOW, "kar");
        turkish(NIGHT, "gece");
        turkish(MONEY, "para");
        turkish(MUSIC, "müzik", "müziğ", "şarkı");
        turkish(LIGHTNING, "şimşek", "şimşeğ", "yıldırım");
        turkish(FLOWERS, "çiçek", "çiçeğ", "lale", "papatya", "güller");
    }
}
