package dev.stellar.indicators.core;

import dev.sixik.unigui.api.render.SimpleTextureHandle;
import dev.sixik.unigui.api.render.TextureHandle;

/**
 * Where the vanilla heart and armor icons live. They are read from the game's own textures, so resource packs
 * (custom hearts included) restyle them.
 */
public interface HudIcons {
    Icon heartContainer();

    Icon heartFull();

    Icon heartHalf();

    Icon armorFull();

    Icon armorEmpty();

    /** One icon: a texture and the UV rectangle inside it (fractions). */
    record Icon(TextureHandle texture, float u0, float v0, float u1, float v1) {
        /** The whole of a standalone sprite file. */
        public static Icon sprite(String id) {
            return new Icon(new SimpleTextureHandle(id, 9, 9), 0.0f, 0.0f, 1.0f, 1.0f);
        }
    }

    /** Pre-1.20.2 layout: everything on {@code textures/gui/icons.png}. */
    static HudIcons legacySheet() {
        TextureHandle sheet = new SimpleTextureHandle("minecraft:textures/gui/icons.png", 256, 256);
        class Sheet implements HudIcons {
            private Icon at(int u, int v) {
                return new Icon(sheet, u / 256.0f, v / 256.0f, (u + 9) / 256.0f, (v + 9) / 256.0f);
            }

            private final Icon container = at(16, 0), full = at(52, 0), half = at(61, 0);
            private final Icon armorFull = at(34, 9), armorEmpty = at(16, 9);

            public Icon heartContainer() { return container; }
            public Icon heartFull() { return full; }
            public Icon heartHalf() { return half; }
            public Icon armorFull() { return armorFull; }
            public Icon armorEmpty() { return armorEmpty; }
        }
        return new Sheet();
    }

    /** 1.20.2+ layout: one file per sprite under {@code textures/gui/sprites/hud}. */
    static HudIcons sprites() {
        Icon container = Icon.sprite("minecraft:textures/gui/sprites/hud/heart/container.png");
        Icon full = Icon.sprite("minecraft:textures/gui/sprites/hud/heart/full.png");
        Icon half = Icon.sprite("minecraft:textures/gui/sprites/hud/heart/half.png");
        Icon armorFull = Icon.sprite("minecraft:textures/gui/sprites/hud/armor_full.png");
        Icon armorEmpty = Icon.sprite("minecraft:textures/gui/sprites/hud/armor_empty.png");
        return new HudIcons() {
            public Icon heartContainer() { return container; }
            public Icon heartFull() { return full; }
            public Icon heartHalf() { return half; }
            public Icon armorFull() { return armorFull; }
            public Icon armorEmpty() { return armorEmpty; }
        };
    }
}
