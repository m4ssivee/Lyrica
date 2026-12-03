package io.github.m4ssivee.lyrica.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.m4ssivee.lyrica.client.compat.FabricCompat;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.resources.Identifier;

@Environment(EnvType.CLIENT)
public final class Keys {
    private static final Category CATEGORY = Category.register(Identifier.fromNamespaceAndPath("lyrica", "main"));
    public static final KeyMapping STUDIO = FabricCompat.registerKey(new KeyMapping("key.lyrica.studio", InputConstants.KEY_K, CATEGORY));
    public static final KeyMapping EARLIER = FabricCompat.registerKey(new KeyMapping("key.lyrica.earlier", InputConstants.KEY_LBRACKET, CATEGORY));
    public static final KeyMapping LATER = FabricCompat.registerKey(new KeyMapping("key.lyrica.later", InputConstants.KEY_RBRACKET, CATEGORY));
    public static final KeyMapping HIDE = FabricCompat.registerKey(new KeyMapping("key.lyrica.hide", InputConstants.KEY_H, CATEGORY));
    public static final KeyMapping CLIP = FabricCompat.registerKey(new KeyMapping("key.lyrica.clip", InputConstants.KEY_F9, CATEGORY));
    public static final KeyMapping PVP = FabricCompat.registerKey(new KeyMapping("key.lyrica.pvp", InputConstants.KEY_J, CATEGORY));

    private Keys() {
    }

    static void init() {
    }
}
