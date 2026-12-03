package io.github.m4ssivee.lyrica.client.compat;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;

/**
 * Keyboard details that differ between versions. Key codes always come from {@link InputConstants#KEY_ESCAPE}
 * and friends: GLFW codes up to 26.2, SDL3 scancodes from 26.3.
 */
@Environment(EnvType.CLIENT)
public final class Input {
    /** Ctrl or Cmd (super) held: the shortcut modifier on every platform. */
    public static final int SHORTCUT = InputConstants.MOD_CONTROL | InputConstants.MOD_SUPER;

    private Input() {
    }

    public static int scancode(KeyEvent event) {
        //? if >=26.3 {
        /*return event.keycode();
        *///?} else {
        return event.scancode();
        //?}
    }

    public static int modifiers(CharacterEvent event) {
        //? if >=26.1 {
        /*return 0;
        *///?} else {
        return event.modifiers();
        //?}
    }
}
