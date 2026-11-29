package io.github.m4ssivee.lyrica.core.pvp;

public final class FightTracker {
    public static final int HIT = 1;
    public static final int WEAPON = 2;
    public static final int LOW_HEALTH = 4;
    public static final int SERVER = 8;
    public static final int ALL = 15;
    private static final long BLEND_MS = 250L;
    private static final long NEVER = -2305843009213693952L;
    private boolean fight;
    private boolean hitPending;
    private long lastTrue = -2305843009213693952L;
    private boolean wasActive;
    private boolean wasDesired;
    private Boolean override;
    private PvpMode mode = PvpMode.AUTOMATIC;
    private float blendFrom;
    private float blendTo;
    private long blendStart;

    public void hitPlayer(long nowMs) {
        this.hitPending = true;
    }

    public void hurtByPlayer(long nowMs) {
        this.hitPending = true;
    }

    public void tick(long nowMs, boolean holdingWeapon, float healthFraction, boolean onListedServer, int triggerMask, PvpMode mode, int calmSeconds) {
        PvpMode was = this.mode;
        this.mode = mode == null ? PvpMode.AUTOMATIC : mode;
        boolean hit = this.hitPending;
        this.hitPending = false;
        if (this.mode == PvpMode.OFF) {
            this.override = null;
            this.set(nowMs, false);
        } else if (this.mode == PvpMode.KEY_ONLY) {
            if (was != PvpMode.KEY_ONLY) {
                // an automatic fight does not carry over: only the key decides from now on
                this.set(nowMs, this.override != null && this.override);
            }
        } else {
            boolean hitTrigger = (triggerMask & 1) != 0 && hit;
            boolean active = hitTrigger
                || (triggerMask & 2) != 0 && holdingWeapon
                || (triggerMask & 4) != 0 && healthFraction < 0.5F
                || (triggerMask & 8) != 0 && onListedServer;
            if (active) {
                this.lastTrue = nowMs;
            }

            boolean desired = active || nowMs - this.lastTrue < calmSeconds * 1000L;
            if (desired != this.wasDesired || hitTrigger || active && !this.wasActive) {
                this.override = null;
            }

            this.wasActive = active;
            this.wasDesired = desired;
            this.set(nowMs, this.override != null ? this.override : desired);
        }
    }

    public void keyToggle(long nowMs) {
        if (this.mode != PvpMode.OFF) {
            this.override = !this.fight;
            this.set(nowMs, this.override);
        }
    }

    public boolean inFight() {
        return this.fight;
    }

    public float blend(long nowMs) {
        float t = Math.max(0.0F, Math.min(1.0F, (float)(nowMs - this.blendStart) / 250.0F));
        return this.blendFrom + (this.blendTo - this.blendFrom) * t;
    }

    public void reset() {
        this.fight = false;
        this.hitPending = false;
        this.lastTrue = -2305843009213693952L;
        this.wasActive = false;
        this.wasDesired = false;
        this.override = null;
        this.blendFrom = 0.0F;
        this.blendTo = 0.0F;
        this.blendStart = 0L;
    }

    private void set(long nowMs, boolean value) {
        if (value != this.fight) {
            this.blendFrom = this.blend(nowMs);
            this.blendTo = value ? 1.0F : 0.0F;
            this.blendStart = nowMs;
            this.fight = value;
        }
    }
}
