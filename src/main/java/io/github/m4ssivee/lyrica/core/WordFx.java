package io.github.m4ssivee.lyrica.core;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;

public final class WordFx {
    private static final Map<WordFx.Kind, List<String>> STARTS = Map.ofEntries(
        Map.entry(
            WordFx.Kind.FIRE,
            List.of(
                "fire",
                "flame",
                "burn",
                "blaze",
                "=hell",
                "=heat",
                "=hot",
                "=lit",
                "smoke",
                "ateş",
                "alev",
                "yanıyor",
                "yandı",
                "yakıyor",
                "yaktı",
                "yangın",
                "cehennem",
                "sıcak"
            )
        ),
        Map.entry(
            WordFx.Kind.LOVE,
            List.of(
                "love",
                "lover",
                "heart",
                "kiss",
                "=baby",
                "darling",
                "honey",
                "aşk",
                "sevi",
                "sevg",
                "sevd",
                "seve",
                "kalp",
                "kalb",
                "öp",
                "gönül",
                "=canım",
                "bebeğim"
            )
        ),
        Map.entry(
            WordFx.Kind.RAIN,
            List.of(
                "rain",
                "tear",
                "=cry",
                "=cries",
                "=crying",
                "ocean",
                "=sea",
                "water",
                "drown",
                "storm",
                "yağmur",
                "gözyaş",
                "ağla",
                "deniz",
                "su",
                "fırtına",
                "dalga"
            )
        ),
        Map.entry(
            WordFx.Kind.STAR,
            List.of(
                "star",
                "=sky",
                "=skies",
                "shine",
                "=light",
                "=lights",
                "moon",
                "=sun",
                "dream",
                "heaven",
                "angel",
                "=gold",
                "diamond",
                "glow",
                "yıldız",
                "gökyüz",
                "ay",
                "güneş",
                "rüya",
                "ışık",
                "parla",
                "melek"
            )
        ),
        Map.entry(WordFx.Kind.SNOW, List.of("snow", "=ice", "=cold", "freez", "frozen", "winter", "=kar", "buz", "soğuk", "=kış")),
        Map.entry(
            WordFx.Kind.NIGHT,
            List.of(
                "night", "dark", "shadow", "ghost", "=soul", "=dead", "=die", "death", "demon", "gece", "karanlık", "gölge", "=ruh", "ruhum", "ölüm", "şeytan"
            )
        ),
        Map.entry(WordFx.Kind.MONEY, List.of("money", "cash", "=rich", "dollar", "para", "zengin", "dolar")),
        Map.entry(
            WordFx.Kind.MUSIC,
            List.of("music", "=song", "=sing", "=singing", "dance", "danci", "=beat", "melod", "rhythm", "radio", "müzik", "şarkı", "dans", "ritim")
        ),
        Map.entry(
            WordFx.Kind.ELECTRIC,
            List.of("electric", "thunder", "lightning", "=power", "energy", "crazy", "=wild", "elektrik", "şimşek", "yıldırım", "enerji", "=deli")
        ),
        Map.entry(WordFx.Kind.FLOWER, List.of("flower", "rose", "bloom", "=spring", "garden", "petal", "çiçek", "=gül", "bahar", "bahçe")),
        Map.entry(WordFx.Kind.WIND, List.of("wind", "=fly", "flying", "=air", "breath", "=free", "rüzgar", "uç", "nefes", "özgür", "kanat"))
    );
    private static final Map<String, WordFx.Kind> CACHE = new HashMap<>();

    private WordFx() {
    }

    public static synchronized WordFx.Kind classify(String word) {
        String w = clean(word);
        return w.length() < 2 ? WordFx.Kind.NONE : CACHE.computeIfAbsent(w, WordFx::find);
    }

    private static WordFx.Kind find(String w) {
        WordFx.Kind best = WordFx.Kind.NONE;
        int bestLength = 0;

        for (Entry<WordFx.Kind, List<String>> e : STARTS.entrySet()) {
            for (String entry : e.getValue()) {
                boolean whole = entry.startsWith("=") || entry.length() <= 2;
                String start = entry.startsWith("=") ? entry.substring(1) : entry;
                boolean hit = whole ? w.equals(start) || w.equals(start + "s") : w.startsWith(start);
                if (hit && start.length() > bestLength) {
                    best = e.getKey();
                    bestLength = start.length();
                }
            }
        }

        return best;
    }

    static String clean(String word) {
        StringBuilder b = new StringBuilder();

        for (char c : word.toLowerCase(Locale.ROOT).toCharArray()) {
            if (Character.isLetter(c)) {
                b.append(c);
            }
        }

        return b.toString();
    }

    public static boolean isChorus(Lyrics lyrics, String text) {
        if (lyrics != null && text != null) {
            String key = clean(text);
            if (key.length() < 6) {
                return false;
            }

            int seen = 0;

            for (Lyrics.Line line : lyrics.lines()) {
                if (key.equals(clean(line.text()))) {
                    if (++seen >= 2) {
                        return true;
                    }
                }
            }

            return false;
        } else {
            return false;
        }
    }

    public enum Kind {
        NONE,
        FIRE,
        LOVE,
        RAIN,
        STAR,
        SNOW,
        NIGHT,
        MONEY,
        MUSIC,
        ELECTRIC,
        FLOWER,
        WIND;
    }
}
