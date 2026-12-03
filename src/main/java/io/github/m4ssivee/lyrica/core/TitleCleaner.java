package io.github.m4ssivee.lyrica.core;

import java.text.Normalizer;
import java.text.Normalizer.Form;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Turns the title/artist a media session reports into something a lyrics database knows.
 * Browsers playing YouTube report the video title ("Artist - Song (Official Video) 4K") and the
 * channel as the artist ("ArtistVEVO", "Artist - Topic", "Some Label Records"). Pure, no I/O.
 */
public final class TitleCleaner {
    /**
     * @param title     main query title: noise, guests and version hints removed
     * @param core      title with every bracketed part removed as well
     * @param artist    main artist ("" when unknown)
     * @param artistFull artist as credited, without "feat." guests (may equal {@code artist})
     * @param guests    featured artists moved out of the title/artist
     * @param hints     version hints such as "Live", "Acoustic", "Remix" (secondary, not in the query)
     * @param altTitle  when the "Artist - Song" split was a guess: the unsplit title (else null)
     * @param altArtist artist to pair with {@code altTitle}
     */
    public record Cleaned(
        String title, String core, String artist, String artistFull, List<String> guests, List<String> hints, String altTitle, String altArtist
    ) {
        public String query() {
            return (this.artist + " " + this.title).strip();
        }

        public boolean hasAlt() {
            return this.altTitle != null;
        }
    }

    private static final Set<String> NOISE = Set.of(
        "official", "officiel", "oficial", "offical", "video", "videoclip", "videoklip", "vid", "audio", "music", "musik", "muzik",
        "lyric", "lyrics", "lyricvideo", "visualizer", "visualiser", "hd", "hq", "uhd", "4k", "8k", "remaster", "remastered", "mv", "m", "v",
        "clip", "klip", "sozleri", "sozler", "sozlu", "sozu", "sarki", "resmi", "explicit", "clean", "with", "new", "full", "premiere",
        "version", "single", "album", "radio", "edit", "only", "high", "quality", "color", "coded", "sub", "subs", "subtitles",
        "altyazi", "altyazili", "turkce", "english", "eng", "out", "now", "and", "by", "the"
    );
    private static final Set<String> HINT = Set.of(
        "live", "canli", "acoustic", "akustik", "remix", "rmx", "cover", "slowed", "sped", "reverb", "nightcore", "instrumental",
        "karaoke", "unplugged", "demo", "performans", "performance", "session", "sessions", "acapella", "8d"
    );
    private static final Pattern NOISE_TOKEN = Pattern.compile("\\d{4}|\\d{3,4}p|\\d{2,3}fps");
    private static final Pattern BRACKET = Pattern.compile("\\s*[(\\[【{]([^()\\[\\]【】{}]*)[)\\]】}]");
    private static final Pattern GUEST_LEAD = Pattern.compile("(?iu)^(?:feat\\.?|ft\\.?|featuring|with)\\s+(.+)$");
    private static final Pattern TITLE_GUEST = Pattern.compile("(?iu)\\s+(?:feat\\.?|ft\\.?|featuring)\\s+(.+)$");
    private static final Pattern ARTIST_FEAT = Pattern.compile("(?iu)\\s+(?:feat\\.?|ft\\.?|featuring)\\s+");
    private static final Pattern ARTIST_ANY = Pattern.compile("(?iu)\\s+(?:feat\\.?|ft\\.?|featuring|x|×|&|with|vs\\.?)\\s+|\\s*[,;/]\\s*");
    private static final Pattern PIPE = Pattern.compile("\\s+(?:\\||//)\\s+|\\s*\\|\\s*");
    private static final Pattern DASH = Pattern.compile("\\s+-\\s+");
    private static final Pattern QUOTED = Pattern.compile("^(.+?)\\s*[-:]?\\s*\"([^\"]+)\"\\s*(.*)$");
    private static final Pattern TRAILING = Pattern.compile(
        "(?iu)\\s*[-:,]?\\s+(?:(?:official|resmi)(?:\\s+(?:music|lyrics?|hd|4k))?\\s+(?:video|audio|klip|clip|visuali[sz]er)"
            + "|(?:music|lyrics?)\\s+video|(?:video\\s+)?klip|official|4k|8k|uhd|hd|hq|\\d{3,4}p|\\d{2,3}fps|lyrics"
            + "|şarkı\\s+sözleri|sözleri|m/v|mv)\\s*$"
    );
    private static final Pattern LABEL = Pattern.compile(
        "(?iuU)\\b(?:records?|recordings|music|müzik|muzik|entertainment|ent\\.|productions?|prodüksiyon|yapım|plak|plakçılık"
            + "|label|tv|television|channel|kanal|media|medya|studios?|network|digital)\\b"
    );
    private static final String[] BROWSERS = {
        "chrome", "msedge", "edge", "firefox", "308046b0af4a39cb", "opera", "brave", "vivaldi", "safari", "yandex", "chromium",
        "librewolf", "waterfox", "browser", "youtube"
    };

    private TitleCleaner() {
    }

    /** True when the reporting app is a web browser (or a YouTube wrapper), whose metadata is video-style. */
    public static boolean isBrowser(String app) {
        if (app == null || app.isBlank()) {
            return false;
        }

        String a = fold(app).replace(" ", "");
        for (String b : BROWSERS) {
            if (a.contains(b)) {
                return true;
            }
        }

        return false;
    }

    public static Cleaned clean(String rawTitle, String rawArtist, boolean browser) {
        String fallback = normalise(rawTitle);
        String reported = normalise(rawArtist);
        String artistClean = cleanArtist(reported);
        boolean channel = isChannel(reported);
        boolean artistKnown = !artistClean.isEmpty() && !isLabel(artistClean);
        List<String> guests = new ArrayList<>();
        List<String> hints = new ArrayList<>();
        String t = stripBrackets(fallback, guests, hints);
        String artistPart = null;
        boolean guess = false;

        List<String> segs = new ArrayList<>(Arrays.asList(PIPE.split(t)));
        dropNoise(segs, hints);
        String main = segs.get(0);
        boolean dashed = false;
        for (String s : segs) {
            if (DASH.matcher(s).find()) {
                main = s;
                dashed = true;
                break;
            }
        }

        boolean mayResplit = browser || channel || !artistKnown;
        if (!dashed && segs.size() >= 2) {
            String other = segs.get(1);
            if (mayResplit || similar(other, artistClean)) {
                artistPart = other;
                guess = artistKnown && !channel && !similar(other, artistClean);
            }
        }

        String title = main;
        if (artistPart == null) {
            List<String> parts = new ArrayList<>(Arrays.asList(DASH.split(main)));
            dropNoise(parts, hints);
            if (parts.size() >= 2) {
                String first = parts.get(0);
                String last = parts.get(parts.size() - 1);
                boolean firstIsArtist = artistKnown && similar(first, artistClean);
                boolean lastIsArtist = artistKnown && similar(last, artistClean);
                if (lastIsArtist && !firstIsArtist) {
                    artistPart = last;
                    title = String.join(" - ", parts.subList(0, parts.size() - 1));
                } else if (mayResplit || firstIsArtist) {
                    artistPart = first;
                    title = String.join(" - ", parts.subList(1, parts.size()));
                    guess = artistKnown && !channel && !firstIsArtist;
                } else {
                    title = String.join(" - ", parts);
                }
            } else {
                title = parts.get(0);
            }
        }

        if (artistPart == null && mayResplit) {
            Matcher q = QUOTED.matcher(title);
            if (q.matches() && !q.group(1).isBlank()) {
                artistPart = q.group(1).strip();
                title = q.group(2);
                guess = artistKnown && !channel && !similar(artistPart, artistClean);
            }
        }

        title = stripTrailing(unquote(title));
        Matcher g = TITLE_GUEST.matcher(title);
        if (g.find()) {
            addGuests(guests, g.group(1));
            title = title.substring(0, g.start()).strip();
        }

        if (title.isBlank()) {
            title = fallback;
            artistPart = null;
            guess = false;
        }

        String artistRaw = artistPart != null ? stripTrailing(unquote(artistPart)) : (artistKnown ? artistClean : "");
        String[] feat = ARTIST_FEAT.split(artistRaw, 2);
        String artistFull = feat[0].strip();
        if (feat.length > 1) {
            addGuests(guests, feat[1]);
        }

        String[] split = ARTIST_ANY.split(artistFull);
        String artist = split.length == 0 ? "" : split[0].strip();
        for (int i = 1; i < split.length; i++) {
            addGuests(guests, split[i]);
        }

        String core = BRACKET.matcher(title).replaceAll("").strip();
        if (core.isEmpty()) {
            core = title;
        }

        String altTitle = null;
        String altArtist = null;
        if (guess) {
            altTitle = stripTrailing(stripBrackets(fallback, new ArrayList<>(), new ArrayList<>()));
            altArtist = artistClean;
        }

        return new Cleaned(squash(title), squash(core), squash(artist), squash(artistFull), List.copyOf(guests), List.copyOf(hints), altTitle, altArtist);
    }

    /** "ArtistVEVO" -> "Artist", "Artist - Topic" -> "Artist", "Artist Official" -> "Artist". Label names are kept. */
    public static String cleanArtist(String raw) {
        String s = normalise(raw);
        s = stripBrackets(s, new ArrayList<>(), new ArrayList<>());
        s = s.replaceAll("(?iu)\\s*-\\s*topic$", "");
        boolean vevo = s.matches("(?iu).*vevo$") && s.length() > 4;
        if (vevo) {
            s = s.replaceAll("(?iu)\\s*vevo$", "");
            s = s.replaceAll("(?<=\\p{Ll})(?=\\p{Lu})", " ");
        }

        s = s.replaceAll("(?iuU)\\s*\\b(?:official|resmi)(?:\\s+(?:youtube\\s+)?(?:channel|kanal[ıi]?|page|account|hesab[ıi]?))?\\s*$", "");
        s = s.replaceAll("(?iu)^(?:official|resmi)\\s+", "");
        s = s.replaceAll("(?<=\\p{L})Official$", "");
        return squash(s);
    }

    /** True when the reported artist looks like a YouTube channel or label rather than a performer. */
    public static boolean isChannel(String raw) {
        String s = normalise(raw);
        if (s.isEmpty()) {
            return false;
        }

        return s.matches("(?iu).*(vevo|\\s-\\stopic)$")
            || s.matches("(?iuU).*\\b(official|resmi)\\b.*")
            || s.matches("(?u).*\\p{L}Official$")
            || isLabel(s);
    }

    static boolean isLabel(String s) {
        return s != null && LABEL.matcher(s).find();
    }

    /** Unicode NFC, straight quotes, ASCII dashes, single spaces; letters (Turkish included) untouched. */
    public static String normalise(String s) {
        if (s == null) {
            return "";
        }

        String t = Normalizer.normalize(s, Form.NFC);
        t = t.replaceAll("[\\u200B-\\u200D\\u2060\\uFEFF]", "");
        t = t.replaceAll("[‘’‚‛′`´]", "'");
        t = t.replaceAll("[“”„‟″«»]", "\"");
        t = t.replaceAll("[‐‑‒–—―−﹘﹣－]", "-");
        t = t.replaceAll("[｜¦]", "|");
        return squash(t);
    }

    /** Lowercase, Turkish dotless i folded, accents removed: for comparisons only. */
    static String fold(String s) {
        String t = s.toLowerCase(Locale.ROOT).replace('ı', 'i');
        return Normalizer.normalize(t, Form.NFD).replaceAll("\\p{M}+", "");
    }

    private static List<String> tokens(String s) {
        List<String> out = new ArrayList<>();
        for (String t : fold(s).split("[^\\p{L}\\p{N}]+")) {
            if (!t.isEmpty()) {
                out.add(t);
            }
        }

        return out;
    }

    static boolean isNoise(String s) {
        List<String> tk = tokens(s);
        if (tk.isEmpty()) {
            return true;
        }

        for (String t : tk) {
            if (!NOISE.contains(t) && !NOISE_TOKEN.matcher(t).matches()) {
                return false;
            }
        }

        return true;
    }

    static boolean hasHint(String s) {
        for (String t : tokens(s)) {
            if (HINT.contains(t)) {
                return true;
            }
        }

        return false;
    }

    private static String stripBrackets(String s, List<String> guests, List<String> hints) {
        // The pattern only matches innermost brackets; kept ones are parked as placeholders so outer ones are seen next pass.
        List<String> kept = new ArrayList<>();
        String t = s;
        while (true) {
            Matcher m = BRACKET.matcher(t);
            StringBuilder out = new StringBuilder();
            boolean any = false;
            while (m.find()) {
                any = true;
                String inner = restore(m.group(1), kept).strip();
                Matcher g = GUEST_LEAD.matcher(inner);
                String repl = "";
                if (isNoise(inner)) {
                    repl = "";
                } else if (g.matches()) {
                    addGuests(guests, g.group(1));
                } else if (hasHint(inner)) {
                    hints.add(inner);
                } else {
                    kept.add(m.group());
                    repl = "\u0001" + (kept.size() - 1) + "\u0002";
                }

                m.appendReplacement(out, Matcher.quoteReplacement(repl));
            }

            m.appendTail(out);
            t = out.toString();
            if (!any) {
                break;
            }
        }

        return squash(restore(t, kept));
    }

    private static String restore(String s, List<String> kept) {
        String t = s;
        for (int i = kept.size() - 1; i >= 0; i--) {
            t = t.replace("\u0001" + i + "\u0002", kept.get(i));
        }

        return t;
    }

    private static void dropNoise(List<String> parts, List<String> hints) {
        for (int i = parts.size() - 1; i >= 1 && parts.size() > 1; i--) {
            String p = parts.get(i);
            if (isNoise(p)) {
                parts.remove(i);
            } else if (hasHint(p) && tokens(p).size() <= 5) {
                hints.add(p.strip());
                parts.remove(i);
            }
        }

        parts.replaceAll(String::strip);
        parts.removeIf(String::isEmpty);
        if (parts.isEmpty()) {
            parts.add("");
        }
    }

    private static String stripTrailing(String s) {
        String t = s.strip();
        String before;
        do {
            before = t;
            String cut = TRAILING.matcher(t).replaceFirst("").strip();
            if (!cut.isEmpty()) {
                t = cut;
            }
        } while (!t.equals(before));

        return t.replaceAll("[\\s\\-:,|]+$", "").strip();
    }

    private static String unquote(String s) {
        String t = s.strip();
        if (t.length() >= 2 && (t.startsWith("\"") && t.endsWith("\"") || t.startsWith("'") && t.endsWith("'"))) {
            return t.substring(1, t.length() - 1).strip();
        }

        return t;
    }

    private static void addGuests(List<String> guests, String text) {
        for (String g : ARTIST_ANY.split(text)) {
            String s = squash(g.replaceAll("[)\\]]+$", ""));
            if (!s.isEmpty() && !guests.contains(s)) {
                guests.add(s);
            }
        }
    }

    private static boolean similar(String a, String b) {
        if (a == null || b == null || a.isBlank() || b.isBlank()) {
            return false;
        }

        String fa = fold(a).replaceAll("[^\\p{L}\\p{N}]+", "");
        String fb = fold(b).replaceAll("[^\\p{L}\\p{N}]+", "");
        return !fa.isEmpty() && !fb.isEmpty() && (fa.equals(fb) || SongMatch.similarity(a, b) >= 0.8);
    }

    private static String squash(String s) {
        return s == null ? "" : s.replaceAll("[\\s\\u00A0\\u2000-\\u200A\\u3000]+", " ").strip();
    }
}
