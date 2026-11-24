package io.github.m4ssivee.lyrica.client;

import com.mojang.blaze3d.platform.InputConstants.Type;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.resources.Identifier;

@Environment(EnvType.CLIENT)
public final class Keys {
    private static final Category CATEGORY = Category.register(Identifier.fromNamespaceAndPath("lyrica", "main"));
    public static final KeyMapping STUDIO = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.lyrica.studio", Type.KEYSYM, 75, CATEGORY));
    public static final KeyMapping EARLIER = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.lyrica.earlier", Type.KEYSYM, 91, CATEGORY));
    public static final KeyMapping LATER = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.lyrica.later", Type.KEYSYM, 93, CATEGORY));
    public static final KeyMapping HIDE = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.lyrica.hide", Type.KEYSYM, 72, CATEGORY));
    public static final KeyMapping CLIP = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.lyrica.clip", Type.KEYSYM, 298, CATEGORY));
    public static final KeyMapping PVP = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.lyrica.pvp", Type.KEYSYM, 74, CATEGORY));

    private Keys() {
    }

    static void init() {
    }
}
