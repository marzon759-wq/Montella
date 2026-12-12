package com.krolasyon.wendigo.client;

import com.krolasyon.wendigo.entity.WendigoEntity;
import com.krolasyon.wendigo.game.Stage;

/** The colour of the light in its eyes: a starving, dull amber; red, as it has fed; a giant's, red and throbbing. */
public final class Eyes {
    private Eyes() {}

    // the glow texture is amber (#ffd04a); these multiply it
    private static final float[] RED = {1f, 0.16f, 0.2f};

    public static float[] tint(WendigoEntity e) {
        float g = e.getGrowth();
        float f = Stage.fed(g);
        float r = 1f, gr = 1f + (RED[1] - 1f) * f, b = 1f + (RED[2] - 1f) * f;
        float dim = 0.82f + 0.18f * f;                                        // starving: the light is weaker
        float giant = Stage.giant(g);
        if (giant > 0) {
            float beat = 0.5f + 0.5f * (float) Math.sin((e.tickCount + e.getId() * 7) * 0.25);
            dim *= 1f - 0.18f * giant * beat;
        }
        return new float[]{r * dim, gr * dim, b * dim};
    }
}
