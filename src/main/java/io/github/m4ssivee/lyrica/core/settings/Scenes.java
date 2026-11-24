package io.github.m4ssivee.lyrica.core.settings;

import io.github.m4ssivee.lyrica.core.motion.Entrance;
import io.github.m4ssivee.lyrica.core.motion.Exit;
import io.github.m4ssivee.lyrica.core.motion.Speed;
import io.github.m4ssivee.lyrica.core.motion.WordFill;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;

public final class Scenes {
    private static final String DEFAULT_ID = "stage";
    private final Settings settings;
    static final int NEON_CYAN = 5108735;
    static final int NEON_MAGENTA = 16727512;

    public Scenes(Settings settings) {
        this.settings = settings;
        if (settings.looks == null) {
            settings.looks = new HashMap<>();
        }

        if (settings.custom == null) {
            settings.custom = new ArrayList<>();
        }

        for (Scene b : builtIns()) {
            settings.looks.putIfAbsent(b.id(), b.look());
        }

        if (this.find(settings.activeScene) == null) {
            settings.activeScene = "stage";
        }
    }

    public static List<Scene> builtIns() {
        return List.of(
            builtIn("stage", "Stage", SceneKind.STAGE),
            builtIn("graffiti", "Graffiti", SceneKind.GRAFFITI),
            builtIn("cinema", "Cinema", SceneKind.CINEMA),
            builtIn("kinetic", "Kinetic", SceneKind.KINETIC),
            builtIn("minimal", "Minimal", SceneKind.MINIMAL),
            remix(),
            neon(),
            chill(),
            street(),
            concert(),
            karaoke()
        );
    }

    private static Scene remix() {
        Look l = new Look();
        l.font = FontChoice.BOLD;
        l.entrance = Entrance.MIX;
        l.fill = WordFill.MIX;
        l.exit = Exit.MIX;
        l.speed = Speed.FOLLOW;
        l.sway = 1;
        l.chorusBig = true;
        l.stretch = true;
        l.wordIcons = true;
        l.screenPulse = true;
        l.chorusBurst = true;
        l.showIntensity = 80;
        return new Scene("remix", "Remix", SceneKind.REMIX, true, l);
    }

    private static Scene neon() {
        Look l = new Look();
        l.edge = Edge.GLOW;
        l.entrance = Entrance.POP;
        l.fill = WordFill.GLOW;
        l.exit = Exit.DUST;
        l.sway = 2;
        l.showIntensity = 90;
        l.colorsFromCover = false;
        l.sungColor = 5108735;
        l.highlightColor = 16727512;
        return new Scene("neon", "Neon", SceneKind.STAGE, true, l);
    }

    private static Scene chill() {
        Look l = new Look();
        l.font = FontChoice.ROUNDED;
        l.entrance = Entrance.RISE;
        l.fill = WordFill.SWEEP;
        l.exit = Exit.FADE;
        l.speed = Speed.CALM;
        l.sway = 1;
        l.showIntensity = 30;
        l.screenPulse = false;
        l.chorusBurst = false;
        return new Scene("chill", "Chill", SceneKind.STAGE, true, l);
    }

    private static Scene street() {
        Look l = builtIn("graffiti", "Graffiti", SceneKind.GRAFFITI).look();
        l.font = FontChoice.POSTER;
        l.allCaps = true;
        l.entrance = Entrance.POP;
        l.exit = Exit.DUST;
        l.colorFromBlocks = false;
        l.edge = Edge.OUTLINE;
        return new Scene("street", "Street", SceneKind.GRAFFITI, true, l);
    }

    private static Scene concert() {
        Look l = builtIn("kinetic", "Kinetic", SceneKind.KINETIC).look();
        l.entrance = Entrance.POP;
        l.fill = WordFill.BOUNCE;
        l.showIntensity = 100;
        l.chorusBurst = true;
        l.screenPulse = true;
        return new Scene("concert", "Concert", SceneKind.KINETIC, true, l);
    }

    private static Scene karaoke() {
        Look l = builtIn("cinema", "Cinema", SceneKind.CINEMA).look();
        l.entrance = Entrance.TYPE;
        l.fill = WordFill.SWEEP;
        l.exit = Exit.FADE;
        return new Scene("karaoke", "Karaoke", SceneKind.CINEMA, true, l);
    }

    private static Scene builtIn(String id, String name, SceneKind kind) {
        Look look = new Look();
        switch (kind) {
            case CINEMA:
            case MINIMAL:
                look.font = FontChoice.BOLD;
                look.stretch = false;
                look.sway = 0;
                look.chorusBurst = false;
                if (kind == SceneKind.MINIMAL) {
                    look.wordIcons = false;
                    look.screenPulse = false;
                }
                break;
            case GRAFFITI:
                look.sway = 0;
                break;
            case KINETIC:
                look.font = FontChoice.POSTER;
                look.allCaps = true;
                look.entrance = Entrance.POP;
                look.sway = 0;
        }

        return new Scene(id, name, kind, true, look);
    }

    private static Scene defaultOf(String id) {
        for (Scene b : builtIns()) {
            if (b.id().equals(id)) {
                return b;
            }
        }

        return null;
    }

    public List<Scene> all() {
        List<Scene> out = new ArrayList<>();

        for (Scene b : builtIns()) {
            out.add(new Scene(b.id(), b.name(), b.kind(), true, this.settings.looks.get(b.id())));
        }

        out.addAll(this.settings.custom);
        return out;
    }

    private Scene find(String id) {
        if (id == null) {
            return null;
        }

        for (Scene s : this.all()) {
            if (s.id().equals(id)) {
                return s;
            }
        }

        return null;
    }

    public Scene active() {
        Scene s = this.find(this.settings.activeScene);
        if (s == null) {
            this.settings.activeScene = "stage";
            s = this.find("stage");
        }

        return s;
    }

    public void activate(String id) {
        if (this.find(id) == null) {
            throw new IllegalArgumentException("Unknown scene: " + id);
        }

        this.settings.activeScene = id;
    }

    public Look activeLook() {
        return this.active().look();
    }

    public Scene saveAs(String name) {
        Scene base = this.active();
        String slug = name == null ? "" : name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", "");
        if (slug.isEmpty()) {
            slug = "scene";
        }

        String id = "my-" + slug;

        for (int n = 2; this.find(id) != null; n++) {
            id = "my-" + slug + "-" + n;
        }

        String shown = name != null && !name.isBlank() ? name.strip() : "My scene";
        Scene s = new Scene(id, shown, base.kind(), false, base.look().copy());
        this.settings.custom.add(s);
        this.settings.activeScene = id;
        return s;
    }

    public void reset(String id) {
        Scene d = defaultOf(id);
        if (d == null) {
            throw new IllegalArgumentException("Only built-in scenes can be reset: " + id);
        }

        this.settings.looks.put(id, d.look());
    }

    public void delete(String id) {
        if (defaultOf(id) != null) {
            throw new IllegalArgumentException("Built-in scenes cannot be deleted: " + id);
        }

        if (!this.settings.custom.removeIf(s -> s.id().equals(id))) {
            throw new IllegalArgumentException("Unknown scene: " + id);
        }

        if (id.equals(this.settings.activeScene)) {
            this.settings.activeScene = "stage";
        }
    }
}
