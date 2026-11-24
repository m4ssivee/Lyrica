package io.github.m4ssivee.lyrica.client.ui.dev;

import io.github.m4ssivee.lyrica.client.Session;
import io.github.m4ssivee.lyrica.client.fx.FxLayer;
import io.github.m4ssivee.lyrica.core.settings.Look;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

@Environment(EnvType.CLIENT)
public final class DevLook {
    private static final Logger LOGGER = LoggerFactory.getLogger("lyrica");
    private static long seen;
    private static int ticks;

    private DevLook() {
    }

    public static void install() {
        if (Boolean.getBoolean("lyrica.dev")) {
            Path file = FabricLoader.getInstance().getGameDir().resolve("lyrica-dev-look.txt");
            ClientTickEvents.END_CLIENT_TICK.register(client -> {
                if (++ticks % 20 == 0 && Files.exists(file)) {
                    try {
                        long m = Files.getLastModifiedTime(file).toMillis();
                        if (m == seen) {
                            return;
                        }

                        seen = m;

                        for (String line : Files.readAllLines(file)) {
                            apply(line.trim());
                        }
                    } catch (Exception e) {
                        LOGGER.warn("DevLook: {}", e.toString());
                    }
                }
            });
        }
    }

    private static void apply(String line) throws ReflectiveOperationException {
        int eq = line.indexOf(61);
        if (!line.isEmpty() && !line.startsWith("#") && eq >= 0) {
            String key = line.substring(0, eq).trim();
            String value = line.substring(eq + 1).trim();
            if (key.equals("fxNoGate")) {
                FxLayer.devNoGate = Boolean.parseBoolean(value);
            } else if (key.equals("scene")) {
                Session.get().activateScene(value);
                LOGGER.info("DevLook: scene {}", value);
            } else {
                Field f = Look.class.getField(key);
                Class<?> t = f.getType();
                Object v;
                if (t == int.class) {
                    v = Integer.decode(value);
                } else if (t == boolean.class) {
                    v = Boolean.parseBoolean(value);
                } else if (t.isEnum()) {
                    @SuppressWarnings({"unchecked", "rawtypes"})
                    Object e = Enum.valueOf((Class) t, value);
                    v = e;
                } else {
                    v = value;
                }

                Object set = v;
                Session.get().edit(look -> {
                    try {
                        f.set(look, set);
                    } catch (IllegalAccessException e) {
                        throw new IllegalStateException(e);
                    }
                });
                LOGGER.info("DevLook: {} = {}", key, value);
            }
        }
    }
}
