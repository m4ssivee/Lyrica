package io.github.m4ssivee.lyrica.core.settings;

import io.github.m4ssivee.lyrica.core.fx.IconPlace;
import io.github.m4ssivee.lyrica.core.motion.Entrance;
import io.github.m4ssivee.lyrica.core.motion.Exit;
import io.github.m4ssivee.lyrica.core.motion.Speed;
import io.github.m4ssivee.lyrica.core.motion.WordFill;

public final class Look {
    public FontChoice font = FontChoice.MINECRAFT;
    public String customFont = "";
    public int sizePercent = 100;
    public int letterSpacing = 0;
    public Edge edge = Edge.SHADOW;
    public boolean colorsFromCover = true;
    public int sungColor = 16777215;
    public int highlightColor = 16742981;
    public int unsungColor = 16777215;
    public int unsungAlpha = 115;
    public boolean allCaps = false;
    public int distance = 18;
    public boolean moveCloser = true;
    public int heightBlocks = 2;
    public boolean fixedInWorld = true;
    public int oldLinesKept = 2;
    /** Off: every new line gets its own spot where you look, and old lines leave instead of piling up. */
    public boolean stackLines = true;
    public int showIntensity = 70;
    public boolean writeWalls = true;
    public boolean writeFloors = true;
    public boolean writeCeilings = false;
    public int scanRange = 16;
    public int minCanvasW = 3;
    public int minCanvasH = 2;
    public int stayLines = 4;
    public boolean colorFromBlocks = false;
    public boolean skipSeeThrough = true;
    public NothingFits nothingFits = NothingFits.FLOAT;
    public boolean showScan = false;
    public Entrance entrance = Entrance.RISE;
    public WordFill fill = WordFill.SWEEP;
    public Exit exit = Exit.FADE;
    public Speed speed = Speed.FOLLOW;
    public boolean chorusBig = true;
    public boolean stretch = true;
    public boolean keyWordsBig = true;
    public int sway = 1;
    public boolean wordIcons = true;
    public IconPlace iconPlace = IconPlace.AUTO;
    public int iconOpacity = 40;
    public int themeMask = 1023;
    public boolean screenPulse = true;
    public boolean chorusBurst = true;
    public boolean blockGlow = true;
    public boolean cameraKick = false;
    public boolean classicParticles = false;

    public Look copy() {
        Look l = new Look();
        l.font = this.font;
        l.customFont = this.customFont;
        l.sizePercent = this.sizePercent;
        l.letterSpacing = this.letterSpacing;
        l.edge = this.edge;
        l.colorsFromCover = this.colorsFromCover;
        l.sungColor = this.sungColor;
        l.highlightColor = this.highlightColor;
        l.unsungColor = this.unsungColor;
        l.unsungAlpha = this.unsungAlpha;
        l.allCaps = this.allCaps;
        l.distance = this.distance;
        l.moveCloser = this.moveCloser;
        l.heightBlocks = this.heightBlocks;
        l.fixedInWorld = this.fixedInWorld;
        l.oldLinesKept = this.oldLinesKept;
        l.stackLines = this.stackLines;
        l.showIntensity = this.showIntensity;
        l.writeWalls = this.writeWalls;
        l.writeFloors = this.writeFloors;
        l.writeCeilings = this.writeCeilings;
        l.scanRange = this.scanRange;
        l.minCanvasW = this.minCanvasW;
        l.minCanvasH = this.minCanvasH;
        l.stayLines = this.stayLines;
        l.colorFromBlocks = this.colorFromBlocks;
        l.skipSeeThrough = this.skipSeeThrough;
        l.nothingFits = this.nothingFits;
        l.showScan = this.showScan;
        l.entrance = this.entrance;
        l.fill = this.fill;
        l.exit = this.exit;
        l.speed = this.speed;
        l.chorusBig = this.chorusBig;
        l.stretch = this.stretch;
        l.keyWordsBig = this.keyWordsBig;
        l.sway = this.sway;
        l.wordIcons = this.wordIcons;
        l.iconPlace = this.iconPlace;
        l.iconOpacity = this.iconOpacity;
        l.themeMask = this.themeMask;
        l.screenPulse = this.screenPulse;
        l.chorusBurst = this.chorusBurst;
        l.blockGlow = this.blockGlow;
        l.cameraKick = this.cameraKick;
        l.classicParticles = this.classicParticles;
        return l;
    }

    public void clamp() {
        if (this.font == null) {
            this.font = FontChoice.MINECRAFT;
        }

        if (this.edge == null) {
            this.edge = Edge.SHADOW;
        }

        if (this.nothingFits == null) {
            this.nothingFits = NothingFits.FLOAT;
        }

        if (this.entrance == null) {
            this.entrance = Entrance.RISE;
        }

        if (this.fill == null) {
            this.fill = WordFill.SWEEP;
        }

        if (this.exit == null) {
            this.exit = Exit.FADE;
        }

        if (this.speed == null) {
            this.speed = Speed.FOLLOW;
        }

        if (this.iconPlace == null) {
            this.iconPlace = IconPlace.AUTO;
        }

        if (this.customFont == null) {
            this.customFont = "";
        }

        this.sizePercent = Math.clamp(this.sizePercent, 50, 200);
        this.letterSpacing = Math.clamp(this.letterSpacing, -2, 8);
        this.unsungAlpha = Math.clamp(this.unsungAlpha, 0, 255);
        this.distance = Math.clamp(this.distance, 4, 40);
        this.heightBlocks = Math.clamp(this.heightBlocks, -4, 10);
        this.oldLinesKept = Math.clamp(this.oldLinesKept, 0, 5);
        this.showIntensity = Math.clamp(this.showIntensity, 0, 100);
        this.scanRange = Math.clamp(this.scanRange, 8, 32);
        this.minCanvasW = Math.clamp(this.minCanvasW, 2, 8);
        this.minCanvasH = Math.clamp(this.minCanvasH, 1, 6);
        this.stayLines = Math.clamp(this.stayLines, 1, 12);
        this.sway = Math.clamp(this.sway, 0, 2);
        this.iconOpacity = Math.clamp(this.iconOpacity, 10, 100);
        this.themeMask &= 1023;
        if (!this.writeWalls && !this.writeFloors && !this.writeCeilings) {
            this.writeWalls = true;
        }

        this.sungColor &= 16777215;
        this.highlightColor &= 16777215;
        this.unsungColor &= 16777215;
    }
}
