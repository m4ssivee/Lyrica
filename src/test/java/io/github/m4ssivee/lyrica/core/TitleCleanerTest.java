package io.github.m4ssivee.lyrica.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.api.Test;

class TitleCleanerTest {
    // reported title ; reported artist (channel) ; browser? ; expected artist ; expected title
    @ParameterizedTest(name = "[{index}] {0} / {1}")
    @CsvSource(delimiter = ';', quoteCharacter = '`', value = {
        // English, YouTube in a browser
        "Rick Astley - Never Gonna Give You Up (Official Music Video) ; Rick Astley ; true ; Rick Astley ; Never Gonna Give You Up",
        "Adele - Hello (Official Video) ; AdeleVEVO ; true ; Adele ; Hello",
        "The Weeknd - Blinding Lights [Official Music Video] 4K ; TheWeekndVEVO ; true ; The Weeknd ; Blinding Lights",
        "Blinding Lights | The Weeknd ; Some Fan Channel ; true ; The Weeknd ; Blinding Lights",
        "Ed Sheeran ft. Khalid - Beautiful People (Lyrics) ; 7clouds ; true ; Ed Sheeran ; Beautiful People",
        "COLDPLAY - YELLOW (Official Audio) ; Coldplay ; true ; COLDPLAY ; YELLOW",
        "Billie Eilish - bad guy (Official Lyric Video) ; Billie Eilish ; true ; Billie Eilish ; bad guy",
        "Imagine Dragons - Believer (Visualizer) ; ImagineDragonsVEVO ; true ; Imagine Dragons ; Believer",
        "Queen – Bohemian Rhapsody (Official Video Remastered) ; Queen Official ; true ; Queen ; Bohemian Rhapsody",
        "Linkin Park - Numb [HD] ; Linkin Park ; true ; Linkin Park ; Numb",
        "Eminem - Lose Yourself [HQ] ; EminemVEVO ; true ; Eminem ; Lose Yourself",
        "Dua Lipa - Levitating (feat. DaBaby) (Official Music Video) ; Dua Lipa ; true ; Dua Lipa ; Levitating",
        "Bad Guy ; Billie Eilish - Topic ; true ; Billie Eilish ; Bad Guy",
        "Calvin Harris x Dua Lipa - One Kiss (Official Video) ; Calvin Harris ; true ; Calvin Harris ; One Kiss",
        "Daft Punk - Get Lucky (Radio Edit) [Official Audio] ; Daft Punk ; true ; Daft Punk ; Get Lucky",
        "Nirvana - Smells Like Teen Spirit (Remastered 2021) 4K ; Nirvana ; true ; Nirvana ; Smells Like Teen Spirit",
        "Avicii - Wake Me Up (Official Video) | HD ; Avicii Official ; true ; Avicii ; Wake Me Up",
        "Pharrell Williams - “Happy” (Official Music Video) ; Pharrell Williams ; true ; Pharrell Williams ; Happy",
        "PSY - GANGNAM STYLE(강남스타일) M/V ; officialpsy ; true ; PSY ; GANGNAM STYLE(강남스타일)",
        "Dua Lipa \"Houdini\" Official Music Video ; Dua Lipa ; true ; Dua Lipa ; Houdini",
        "Mr. Brightside ; Some Label Records ; true ; '' ; Mr. Brightside",
        "Bohemian Rhapsody - Remastered 2011 ; Queen ; false ; Queen ; Bohemian Rhapsody",
        "Shape of You ; Ed Sheeran ; false ; Ed Sheeran ; Shape of You",
        "Hello ; Adele ; false ; Adele ; Hello",
        // Turkish
        "Sezen Aksu - Gidiyorum (Official Video) | Klip ; Sezen Aksu ; true ; Sezen Aksu ; Gidiyorum",
        "Tarkan - Şımarık (Sözleri / Lyrics) ; Tarkan ; true ; Tarkan ; Şımarık",
        "Mabel Matiz - Antidepresan (Official Video) ; Mabel Matiz ; true ; Mabel Matiz ; Antidepresan",
        "Sertab Erener - Aşk (Şarkı Sözleri) ; Turkish Lyrics Channel ; true ; Sertab Erener ; Aşk",
        "Müslüm Gürses - Paramparça (Resmi Video) ; Müslüm Gürses Resmi ; true ; Müslüm Gürses ; Paramparça",
        "Manuş Baba - Eteğini Giyerim (Official Video) ; Netd Müzik ; true ; Manuş Baba ; Eteğini Giyerim",
        "ŞEBNEM FERAH - SİGARA (OFFICIAL AUDIO) ; Şebnem Ferah ; true ; ŞEBNEM FERAH ; SİGARA",
        "Ezhel - Felaket (Klip) ; EzhelOfficial ; true ; Ezhel ; Felaket",
        "Duman - Bu Akşam (Canlı Performans) ; Duman ; true ; Duman ; Bu Akşam",
        "Gülşen ft. Ozan Çolakoğlu - Bangır Bangır (Official Video) ; Gülşen ; true ; Gülşen ; Bangır Bangır",
        "Yalın — Ki Sen ; Yalın - Topic ; true ; Yalın ; Ki Sen",
        "Kalbim Çukurova | Mehmet Güreli ; DMC ; true ; Mehmet Güreli ; Kalbim Çukurova",
        "Çakkıdı ; Ajda Pekkan - Topic ; true ; Ajda Pekkan ; Çakkıdı",
        "Ceza - Holocaust 4K Video Klip ; Ceza ; true ; Ceza ; Holocaust",
        "Sıla - Yan Benimle Şarkı Sözleri ; Lyrics TR ; true ; Sıla ; Yan Benimle",
    })
    void cleansYouTubeStyleTitles(String title, String artist, boolean browser, String wantArtist, String wantTitle) {
        TitleCleaner.Cleaned c = TitleCleaner.clean(title, artist, browser);
        String expectArtist = wantArtist.equals("''") ? "" : wantArtist;
        assertEquals(expectArtist, c.artist(), "artist of " + title);
        assertEquals(wantTitle, c.title(), "title of " + title);
    }

    @Test
    void guestsLeaveTheTitleAndArtist() {
        TitleCleaner.Cleaned c = TitleCleaner.clean("Ed Sheeran ft. Khalid - Beautiful People (Lyrics)", "7clouds", true);
        assertEquals(List.of("Khalid"), c.guests());
        TitleCleaner.Cleaned d = TitleCleaner.clean("Levitating (feat. DaBaby)", "Dua Lipa", false);
        assertEquals("Levitating", d.title());
        assertEquals(List.of("DaBaby"), d.guests());
        TitleCleaner.Cleaned e = TitleCleaner.clean("Stay - The Kid LAROI & Justin Bieber", "The Kid LAROI", true);
        assertEquals("The Kid LAROI", e.artist());
        assertEquals("Stay", e.title());
        assertEquals(List.of("Justin Bieber"), e.guests());
        TitleCleaner.Cleaned f = TitleCleaner.clean("Song Name featuring Someone", "Artist", false);
        assertEquals("Song Name", f.title());
        assertEquals(List.of("Someone"), f.guests());
    }

    @Test
    void versionInformationBecomesAHint() {
        TitleCleaner.Cleaned live = TitleCleaner.clean("Duman - Bu Akşam (Canlı Performans)", "Duman", true);
        assertEquals(List.of("Canlı Performans"), live.hints());
        TitleCleaner.Cleaned acoustic = TitleCleaner.clean("Artist - Song (Acoustic Version)", "Artist", true);
        assertEquals("Song", acoustic.title());
        assertEquals(List.of("Acoustic Version"), acoustic.hints());
        TitleCleaner.Cleaned remix = TitleCleaner.clean("Song - Skrillex Remix", "Artist", false);
        assertEquals("Song", remix.title());
        assertEquals(List.of("Skrillex Remix"), remix.hints());
    }

    @Test
    void meaningfulBracketsStayInTheTitleButNotInCore() {
        TitleCleaner.Cleaned c = TitleCleaner.clean("Taylor Swift - Love Story (Taylor's Version) [Official Lyric Video]", "TaylorSwiftVEVO", true);
        assertEquals("Taylor Swift", c.artist());
        assertEquals("Love Story (Taylor's Version)", c.title());
        assertEquals("Love Story", c.core());
    }

    @Test
    void channelNamesAreCleaned() {
        assertEquals("Adele", TitleCleaner.cleanArtist("AdeleVEVO"));
        assertEquals("Taylor Swift", TitleCleaner.cleanArtist("TaylorSwiftVEVO"));
        assertEquals("Billie Eilish", TitleCleaner.cleanArtist("Billie Eilish - Topic"));
        assertEquals("Tarkan", TitleCleaner.cleanArtist("Tarkan Official"));
        assertEquals("Ezhel", TitleCleaner.cleanArtist("EzhelOfficial"));
        assertEquals("Müslüm Gürses", TitleCleaner.cleanArtist("Müslüm Gürses Resmi"));
        assertTrue(TitleCleaner.isChannel("Some Label Records"));
        assertTrue(TitleCleaner.isChannel("AdeleVEVO"));
        assertTrue(TitleCleaner.isChannel("Netd Müzik"));
        assertFalse(TitleCleaner.isChannel("Sezen Aksu"));
        assertFalse(TitleCleaner.isChannel("Queen"));
    }

    @Test
    void spotifyStyleMetadataIsLeftAlone() {
        TitleCleaner.Cleaned c = TitleCleaner.clean("Song - From \"Some Movie\"", "Real Artist", false);
        assertEquals("Real Artist", c.artist());
        assertEquals("Song - From \"Some Movie\"", c.title());
        assertNull(c.altTitle());
        TitleCleaner.Cleaned hyphen = TitleCleaner.clean("Jay-Z", "Someone", false);
        assertEquals("Jay-Z", hyphen.title());
    }

    @Test
    void guessedSplitKeepsTheOtherReading() {
        TitleCleaner.Cleaned c = TitleCleaner.clean("Part One - Part Two", "Real Band", true);
        assertEquals("Part One", c.artist());
        assertEquals("Part Two", c.title());
        assertEquals("Part One - Part Two", c.altTitle());
        assertEquals("Real Band", c.altArtist());
    }

    @Test
    void quotesDashesAndSpacesAreNormalisedAndTurkishLettersKept() {
        assertEquals("Don't - Stop", TitleCleaner.normalise("Don’t  —  Stop​"));
        assertEquals("İstanbul'u Dinliyorum Şğüöçı", TitleCleaner.normalise("  İstanbul’u   Dinliyorum Şğüöçı "));
        TitleCleaner.Cleaned c = TitleCleaner.clean("Orhan Gencebay - Batsın Bu Dünya (Official Video)", "", true);
        assertEquals("Orhan Gencebay", c.artist());
        assertEquals("Batsın Bu Dünya", c.title());
    }

    @Test
    void browsersAreRecognised() {
        assertTrue(TitleCleaner.isBrowser("chrome.exe"));
        assertTrue(TitleCleaner.isBrowser("MSEdge"));
        assertTrue(TitleCleaner.isBrowser("308046B0AF4A39CB"));
        assertTrue(TitleCleaner.isBrowser("Firefox"));
        assertFalse(TitleCleaner.isBrowser("Spotify.exe"));
        assertFalse(TitleCleaner.isBrowser(""));
    }
}
