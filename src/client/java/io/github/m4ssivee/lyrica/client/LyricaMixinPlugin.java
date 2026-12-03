package io.github.m4ssivee.lyrica.client;

import java.util.List;
import java.util.Set;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * Checks after each mixin is applied that its hook really is called from the game's code. The
 * injectors are optional (a mismatch must not crash the game), so a miss is logged here and the
 * matching clip-mode option is shown as not available.
 */
public final class LyricaMixinPlugin implements IMixinConfigPlugin {
    private static final Logger LOG = LoggerFactory.getLogger("lyrica");
    /** Only 1.21.9 needs the world render mixin (its Fabric API has no world render event). */
    //? if =1.21.9 {
    /*private static final boolean WORLD_HOOK = true;
    *///?} else {
    private static final boolean WORLD_HOOK = false;
    //?}
    /** Before 1.21.4 Fabric cannot replace vanilla HUD layers: clip mode hides them with HudHideMixin and friends. */
    //? if <1.21.4 {
    /*private static final boolean HUD_HOOK = true;
    *///?} else {
    private static final boolean HUD_HOOK = false;
    //?}
    private static volatile boolean handHooked;
    private static volatile boolean hudHooked;
    private static volatile boolean nameTagHooked;

    public static boolean handHooked() {
        return handHooked;
    }

    public static boolean nameTagHooked() {
        return nameTagHooked;
    }

    /** Before 1.21.4: whether HudHideMixin attached to the game's HUD (Gui). */
    public static boolean hudHooked() {
        return hudHooked;
    }

    private static boolean calls(ClassNode target, String handler) {
        for (MethodNode m : target.methods) {
            if (m.name.contains(handler)) {
                continue;
            }
            for (AbstractInsnNode insn : m.instructions) {
                if (insn instanceof MethodInsnNode call && call.name.contains(handler)) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
        if (mixinClassName.endsWith(".NameTagMixin")) {
            nameTagHooked = calls(targetClass, "lyrica$hideName");
            report("name tags", nameTagHooked, targetClassName);
        } else if (mixinClassName.endsWith(".WorldHookMixin")) {
            if (calls(targetClass, "lyrica$afterEntities")) {
                LOG.info("Lyrica: world render hook attached ({})", targetClassName);
            } else {
                LOG.warn("Lyrica: the world render hook found nothing to attach to in {}; lyrics in the world are off on this version", targetClassName);
            }
        } else if (mixinClassName.endsWith(".HudHideMixin")) {
            hudHooked = calls(targetClass, "lyrica$hideHud");
            report("HUD", hudHooked, targetClassName);
        } else if (mixinClassName.endsWith(".BossBarHideMixin") || mixinClassName.endsWith(".SubtitleHideMixin")) {
            if (!calls(targetClass, "lyrica$hideHud")) {
                LOG.warn("Lyrica: the HUD hook found nothing to attach to in {}", targetClassName);
            }
        } else if (mixinClassName.endsWith(".HandMixin")) {
            handHooked = calls(targetClass, "lyrica$hideHand");
            report("hand", handHooked, targetClassName);
        }
    }

    private static void report(String what, boolean ok, String target) {
        if (ok) {
            LOG.info("Lyrica: clip mode can hide the {} ({})", what, target);
        } else {
            LOG.warn("Lyrica: the {} hook found nothing to attach to in {}; clip mode cannot hide the {} on this version", what, target, what);
        }
    }

    @Override
    public void onLoad(String mixinPackage) {
    }

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        if (mixinClassName.endsWith(".WorldHookMixin")) {
            return WORLD_HOOK;
        }

        if (mixinClassName.endsWith(".HudHideMixin") || mixinClassName.endsWith(".BossBarHideMixin") || mixinClassName.endsWith(".SubtitleHideMixin")) {
            return HUD_HOOK;
        }

        return true;
    }

    @Override
    public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {
    }

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {
    }
}
