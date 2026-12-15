package io.github.m4ssivee.lyrica.client;

import io.github.m4ssivee.lyrica.client.compat.Mc;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
//? if >=26.3 {
/*import com.mojang.renderpearl.api.textures.FilterMode;
*///?} else if >=1.21.11 {
import com.mojang.blaze3d.textures.FilterMode;
//?}
import io.github.m4ssivee.lyrica.core.Palette;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.util.concurrent.Executor;
import java.util.function.Supplier;
import javax.imageio.ImageIO;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.Minecraft;
//? if >=26.4 {
/*import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
*///?} else {
import net.minecraft.client.renderer.texture.DynamicTexture;
//?}
import net.minecraft.resources.Identifier;

@Environment(EnvType.CLIENT)
public final class CoverArt {
    public static final int SIZE = 128;
    private static final float RADIUS = 17.23077F;
    private final Executor executor;
    private String requestedPath = "";
    private volatile CoverArt.Decoded decoded;
    private volatile String failedPath = "";
    private Identifier texture;
    //? if >=26.4 {
    /*/^* The GPU texture behind {@link #texture} (26.4: registered as an external texture, which Lyrica closes itself). ^/
    private TextureResources resources;
    *///?}
    private Palette palette;
    private int counter;

    public CoverArt(Executor executor) {
        this.executor = executor;
    }

    public Identifier texture() {
        return this.texture;
    }

    public Palette palette() {
        return this.palette;
    }

    public String path() {
        return this.texture == null ? null : this.requestedPath;
    }

    public String failedPath() {
        return this.failedPath;
    }

    public void update(String path) {
        String wanted = path == null ? "" : path;
        if (!wanted.equals(this.requestedPath)) {
            this.requestedPath = wanted;
            this.decoded = null;
            this.release();
            this.palette = null;
            if (!wanted.isEmpty()) {
                this.executor.execute(() -> this.decode(wanted));
            }
        }

        CoverArt.Decoded ready = this.decoded;
        if (ready != null && ready.path().equals(this.requestedPath)) {
            this.decoded = null;
            this.upload(ready);
        }
    }

    private void decode(String path) {
        File file = new File(path);
        long lastSize = -1L;

        for (int attempt = 0; attempt < 10; attempt++) {
            long size = file.length();
            if (size > 0L && size == lastSize) {
                break;
            }

            lastSize = size;

            try {
                Thread.sleep(60L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }

        try {
            BufferedImage source = ImageIO.read(file);
            if (source == null) {
                this.failedPath = path;
                return;
            }

            int[] pixels = cropAndScale(source);
            Palette p = Palette.fromPixels(pixels);
            roundCorners(pixels);
            this.decoded = new CoverArt.Decoded(path, pixels, p);
        } catch (IOException | RuntimeException e) {
            this.failedPath = path;
        }
    }

    private static int[] cropAndScale(BufferedImage source) {
        int side = Math.min(source.getWidth(), source.getHeight());
        int sx = (source.getWidth() - side) / 2;
        int sy = (source.getHeight() - side) / 2;
        int[] src = source.getRGB(sx, sy, side, side, null, 0, side);
        int[] out = new int[16384];
        double step = side / 128.0;

        for (int y = 0; y < 128; y++) {
            int y0 = (int)Math.floor(y * step);
            int y1 = Math.max(y0 + 1, (int)Math.floor((y + 1) * step));

            for (int x = 0; x < 128; x++) {
                int x0 = (int)Math.floor(x * step);
                int x1 = Math.max(x0 + 1, (int)Math.floor((x + 1) * step));
                long r = 0L;
                long g = 0L;
                long b = 0L;
                long n = 0L;

                for (int yy = y0; yy < Math.min(y1, side); yy++) {
                    for (int xx = x0; xx < Math.min(x1, side); xx++) {
                        int c = src[yy * side + xx];
                        r += c >> 16 & 0xFF;
                        g += c >> 8 & 0xFF;
                        b += c & 0xFF;
                        n++;
                    }
                }

                n = Math.max(1L, n);
                out[y * 128 + x] = 0xFF000000 | (int)(r / n) << 16 | (int)(g / n) << 8 | (int)(b / n);
            }
        }

        return out;
    }

    private static void roundCorners(int[] pixels) {
        for (int y = 0; y < 128; y++) {
            for (int x = 0; x < 128; x++) {
                float cx = Math.max(17.23077F, Math.min(110.769226F, x + 0.5F));
                float cy = Math.max(17.23077F, Math.min(110.769226F, y + 0.5F));
                float d = (float)Math.hypot(x + 0.5F - cx, y + 0.5F - cy);
                float a = Math.max(0.0F, Math.min(1.0F, 17.23077F - d + 0.5F));
                if (a < 1.0F) {
                    int i = y * 128 + x;
                    pixels[i] = Math.round(a * 255.0F) << 24 | pixels[i] & 16777215;
                }
            }
        }
    }

    private void upload(CoverArt.Decoded d) {
        NativeImage image = new NativeImage(128, 128, false);

        for (int y = 0; y < 128; y++) {
            for (int x = 0; x < 128; x++) {
                Mc.setPixel(image, x, y, d.pixels()[y * 128 + x]);
            }
        }

        Identifier id = Identifier.fromNamespaceAndPath("lyrica", "cover/" + this.counter++);
        //? if >=26.4 {
        /*// 26.4 removed DynamicTexture: the image goes into a GPU texture with a linear clamp-to-edge sampler, registered
        // as an external texture. The texture manager does not own it, so release() closes it.
        TextureResources uploaded = TextureResources.from2dImage(() -> "lyrica cover", image,
            RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
        image.close();
        this.release();
        Minecraft.getInstance().getTextureManager().registerProvider(id, new ExternalTextureProvider(uploaded));
        this.resources = uploaded;
        *///?} else {
        //? if >=1.21.5 {
        DynamicTexture dynamic = new DynamicTexture(() -> "lyrica cover", image) {
        //?} else {
        /*DynamicTexture dynamic = new DynamicTexture(image) {
        *///?}
            {
                //? if >=1.21.11 {
                this.sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR);
                //?} else if >=1.21.4 {
                /*this.setFilter(true, false);
                this.setClamp(true);
                *///?} else {
                /*// No setClamp before 1.21.4: the texture was just uploaded and bound on the render thread.
                this.setFilter(true, false);
                this.bind();
                com.mojang.blaze3d.platform.GlStateManager._texParameter(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, org.lwjgl.opengl.GL11.GL_TEXTURE_WRAP_S, org.lwjgl.opengl.GL12.GL_CLAMP_TO_EDGE);
                com.mojang.blaze3d.platform.GlStateManager._texParameter(org.lwjgl.opengl.GL11.GL_TEXTURE_2D, org.lwjgl.opengl.GL11.GL_TEXTURE_WRAP_T, org.lwjgl.opengl.GL12.GL_CLAMP_TO_EDGE);
                *///?}
            }
        };
        this.release();
        Minecraft.getInstance().getTextureManager().register(id, dynamic);
        //?}
        this.texture = id;
        this.palette = d.palette();
    }

    private void release() {
        if (this.texture != null) {
            Minecraft.getInstance().getTextureManager().release(this.texture);
            this.texture = null;
        }
        //? if >=26.4 {
        /*if (this.resources != null) {
            this.resources.close();
            this.resources = null;
        }
        *///?}
    }

    public void close() {
        this.release();
    }

    @Environment(EnvType.CLIENT)
    private record Decoded(String path, int[] pixels, Palette palette) {
    }
}
