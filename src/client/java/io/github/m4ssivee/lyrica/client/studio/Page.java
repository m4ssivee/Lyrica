package io.github.m4ssivee.lyrica.client.studio;

import io.github.m4ssivee.lyrica.client.ui.Widget;
import io.github.m4ssivee.lyrica.core.ui.Rect;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public interface Page {
    String id();

    String title();

    boolean available();

    default boolean showsSongCard() {
        return true;
    }

    default void opened() {
    }

    void build(Rect area, List<Widget> out);

    static Page empty(String id, String title, boolean available) {
        return new Page() {
            @Override
            public String id() {
                return id;
            }

            @Override
            public String title() {
                return title;
            }

            @Override
            public boolean available() {
                return available;
            }

            @Override
            public void build(Rect area, List<Widget> out) {
            }
        };
    }
}
