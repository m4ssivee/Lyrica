package io.github.m4ssivee.lyrica.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.m4ssivee.lyrica.client.compat.FabricCompat;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.KeyMapping;

@Environment(EnvType.CLIENT)
public final class Keys {
    public static final KeyMapping STUDIO = FabricCompat.registerKey(FabricCompat.keyMapping("key.lyrica.studio", InputConstants.KEY_K, "main"));
    public static final KeyMapping EARLIER = FabricCompat.registerKey(FabricCompat.keyMapping("key.lyrica.earlier", InputConstants.KEY_LBRACKET, "main"));
    public static final KeyMapping LATER = FabricCompat.registerKey(FabricCompat.keyMapping("key.lyrica.later", InputConstants.KEY_RBRACKET, "main"));
    public static final KeyMapping HIDE = FabricCompat.registerKey(FabricCompat.keyMapping("key.lyrica.hide", InputConstants.KEY_H, "main"));
    public static final KeyMapping CLIP = FabricCompat.registerKey(FabricCompat.keyMapping("key.lyrica.clip", InputConstants.KEY_F9, "main"));
    public static final KeyMapping PVP = FabricCompat.registerKey(FabricCompat.keyMapping("key.lyrica.pvp", InputConstants.KEY_J, "main"));

    private Keys() {
    }

    static void init() {
    }
}
