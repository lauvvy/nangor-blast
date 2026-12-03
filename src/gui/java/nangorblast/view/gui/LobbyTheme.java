package nangorblast.view.gui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.scenes.scene2d.ui.Button.ButtonStyle;
import com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle;
import com.badlogic.gdx.scenes.scene2d.ui.Slider.SliderStyle;
import com.badlogic.gdx.scenes.scene2d.ui.TextField.TextFieldStyle;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.NinePatchDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;
import java.util.Arrays;
import nangorblast.view.gui.DeeperStyle.Helmet;
import nangorblast.view.gui.DeeperStyle.Outfit;
import nangorblast.view.gui.DeeperStyle.Skin;

/** Reusable lobby styles and the generated textures they own. */
final class LobbyTheme implements Disposable {

    private static final int INK = 0xF9F1FFFF;
    private static final int MINT = 0xC7E8DDFF;
    private static final int PLUM = 0x211831FF;
    private static final int FOCUS = 0xD6C2FFFF;
    private static final int LAVENDER = 0xE5D7FBFF;
    private final Array<Texture> textures = new Array<>();
    private final Array<BitmapFont> fonts = new Array<>();
    private final BitmapFont small = font("Regular", 15, false);
    private final BitmapFont body = font("Bold", 20, false);
    private final BitmapFont large = font("Bold", 29, false);
    private final BitmapFont display = font("Bold", 54, true);

    final LabelStyle primaryText = style(body, PLUM);
    final LabelStyle primaryKey = style(small, PLUM);
    final LabelStyle action = style(body, INK);
    final LabelStyle option = style(small, INK);
    final LabelStyle muted = style(small, 0xCBBBDDFF);
    final LabelStyle warning = style(small, 0xFFC5B4FF);
    final LabelStyle section = style(small, LAVENDER);
    final LabelStyle heading = style(large, INK);
    final LabelStyle displayTitle = style(display, INK);
    final LabelStyle displayAccent = style(display, LAVENDER);
    final Drawable menu = raisedPanel(0x251A3AFA, 0xB897E7FF, 0x513573FF, 16, 10);
    final Drawable modalShade = solid(0x140B21AF);
    final Drawable hero = raisedPanel(0x2F224CBF, 0xD4B5FCFF, 0x654392FF, 16, 12);
    final Drawable heroCaption = raisedPanel(0x2D2047F7, 0x9B7FC5FF, 0x3F2C5FFF, 12, 5);
    final Drawable primaryHint = panel(0x3A5C4931, 0x3A5C4948, 8, 11);
    final Drawable spotlight = spotlight();
    final Drawable playIcon = icon(false);
    final Drawable wardrobeIcon = icon(true);
    final Drawable wardrobeContents = panel(0x382949D9, 0x6A5184B5);
    final TextFieldStyle hexInput = hexInputStyle();
    final SliderStyle volumeSlider = volumeSliderStyle();
    private final Drawable[] skins = Arrays.stream(Skin.values()).map(this::skinArtwork).toArray(Drawable[]::new);
    private final Drawable[] outfits = Arrays.stream(Outfit.values()).map(this::outfitArtwork).toArray(Drawable[]::new);
    private final Drawable[] helmets = Arrays.stream(Helmet.values()).map(this::helmetArtwork).toArray(Drawable[]::new);

    final ButtonStyle primary = buttons(0xFF9E83FF, 0xFFB39EFF, 0xED7E67FF, 0xFFCEB4FF, 0xFFF4D7FF, true);
    final ButtonStyle customizeAction = buttons(0x71D6C6FF, 0x8BE7D9FF, 0x59BAADFF, 0xA5F1E3FF, 0xE8FFF4FF, true);
    final ButtonStyle secondary = buttons(0x453360FF, 0x564475FF, 0x382851FF, 0x8364AAFF, FOCUS);
    final ButtonStyle quiet = buttons(0x332546FF, 0x463658FF, 0x281E37FF, 0x695486FF, FOCUS);
    final ButtonStyle customization = buttons(0x3A2A52FF, 0x4C3A65FF, 0x312142FF, 0x775D98FF, FOCUS);
    final ButtonStyle wardrobeTab = buttons(0x332546FF, 0x634776FF, 0x2E213BFF, 0x7A5C95FF, FOCUS);
    final ButtonStyle playerSelector = buttons(0x392C51FF, 0x3B6864FF, 0x2B2141FF, 0x80649DFF, FOCUS);

    Drawable skinIcon(Skin skin) {
        return skins[skin.ordinal()];
    }

    Drawable outfitIcon(Outfit outfit) {
        return outfits[outfit.ordinal()];
    }

    Drawable helmetIcon(Helmet helmet) {
        return helmets[helmet.ordinal()];
    }

    Texture loadWordmark() {
        var art = Gdx.files.classpath("art/nangor-blast-wordmark.png");
        if (!art.exists()) {
            return null;
        }
        Texture image = new Texture(art);
        image.setFilter(TextureFilter.Linear, TextureFilter.Linear);
        textures.add(image);
        return image;
    }

    private ButtonStyle buttons(int base, int hover, int down, int edge, int focus) {
        return buttons(base, hover, down, edge, focus, false);
    }

    private ButtonStyle buttons(int base, int hover, int down, int edge, int focus, boolean raised) {
        Drawable normal = panel(base, edge, 15, 18, raised);
        Drawable selected = panel(hover, MINT, 15, 18, raised);
        ButtonStyle style = new ButtonStyle(normal, panel(down, focus), selected);
        style.over = panel(hover, edge, 15, 18, raised);
        style.focused = panel(base, focus, 15, 18, raised);
        style.checkedFocused = panel(hover, focus, 15, 18, raised);
        style.checkedOver = selected;
        style.pressedOffsetY = -2;
        return style;
    }

    private TextFieldStyle hexInputStyle() {
        Drawable cursor = solid(INK);
        cursor.setMinWidth(2);
        TextFieldStyle style = new TextFieldStyle(small, new Color(INK), cursor,
                solid(0x7E599EFF), panel(0x261C38FF, 0x8C72AEFF, 8, 11));
        style.focusedBackground = panel(0x2D2142FF, FOCUS, 8, 11);
        return style;
    }

    private SliderStyle volumeSliderStyle() {
        Drawable track = panel(0x231734FF, 0x6B5288FF, 5, 7);
        track.setMinHeight(15);
        Drawable knob = panel(0x72D7CBFF, 0xC1FFF2FF, 9, 11);
        knob.setMinWidth(27);
        knob.setMinHeight(27);
        SliderStyle style = new SliderStyle(track, knob);
        style.knobBefore = panel(0x559E9EFF, 0x91D3D2FF, 5, 7);
        style.knobBefore.setMinHeight(15);
        return style;
    }

    private Drawable solid(int rgba) {
        Pixmap pixmap = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        try {
            pixmap.drawPixel(0, 0, rgba);
            return new TextureRegionDrawable(texture(pixmap));
        } finally {
            pixmap.dispose();
        }
    }

    private Drawable panel(int fill, int border) {
        return panel(fill, border, 15, 18);
    }

    private Drawable panel(int fill, int border, int radius, int inset) {
        return panel(fill, border, radius, inset, false);
    }

    private Drawable panel(int fill, int border, int radius, int inset, boolean raised) {
        return unsizedPatch(patchTexture(fill, border, radius, raised), inset, inset, inset, inset);
    }

    private Drawable raisedPanel(int faceRgba, int rimRgba, int sideRgba, int radius, int depth) {
        int size = 76;
        float inset = 3;
        int offsetX = Math.round(depth * .62f);
        float right = size - 5 - offsetX;
        float bottom = size - 6 - depth;
        var face = new Color(faceRgba);
        var rim = new Color(rimRgba);
        var side = new Color(sideRgba);
        var shadow = new Color(0x120A22FF);
        var pixel = new Color();
        var bevel = new Color();
        var faceShade = new Color();
        Pixmap pixels = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        try {
            pixels.setBlending(Pixmap.Blending.None);
            for (int row = 0; row < size; row++) {
                float y = row + .5f;
                float lightOnFace = 1 + .25f * Math.max(0, 1 - (y - inset) / 13)
                        - .16f * Math.max(0, 1 - (bottom - y) / 10);
                faceShade.set(face).mul(lightOnFace, lightOnFace, lightOnFace, 1);
                for (int col = 0; col < size; col++) {
                    float x = col + .5f;
                    float distance = roundedDistance(x, y, inset, right, bottom, radius);
                    float sideDistance = Math.max(
                            roundedDistance(x - offsetX, y - depth, inset, right, bottom, radius),
                            roundedDistance(x - offsetX * .5f, y - depth * .5f, inset, right, bottom, radius));
                    pixel.set(shadow);
                    float shadowDistance = roundedDistance(x - offsetX - 1, y - depth - 2,
                            inset, right, bottom, radius);
                    pixel.a = .68f * Math.clamp((shadowDistance + 2.5f) / 3, 0, 1);
                    if (sideDistance > -.5f) {
                        float depthShade = Math.clamp(.79f + .019f * (bottom - y), .49f, .96f);
                        bevel.set(side).mul(depthShade, depthShade, depthShade, 1);
                        pixel.lerp(bevel, Math.clamp(sideDistance + .5f, 0, 1));
                    }
                    if (distance > -.5f) {
                        float tangentX = Math.max(0, x - right + radius) - Math.max(0, inset + radius - x);
                        float tangentY = Math.max(0, y - bottom + radius) - Math.max(0, inset + radius - y);
                        float light = Math.clamp(.57f - (.22f * tangentX + .29f * tangentY) / radius, 0, 1);
                        float glint = .32f * light * Math.max(0, 1 - Math.abs(distance - 1.3f));
                        bevel.set(side).lerp(rim, light).lerp(Color.WHITE, glint);
                        bevel.lerp(faceShade, Math.clamp((distance - 3.5f) / 1.6f, 0, 1));
                        pixel.lerp(bevel, Math.clamp(distance + .5f, 0, 1));
                    }
                    pixels.drawPixel(col, row, Color.rgba8888(pixel));
                }
            }
            return unsizedPatch(texture(pixels), radius + 4, radius + 6 + offsetX,
                    radius + 4, radius + 7 + depth);
        } finally {
            pixels.dispose();
        }
    }

    private static float roundedDistance(float x, float y, float inset, float right, float bottom, float radius) {
        float dx = Math.max(0, Math.max(inset + radius - x, x - right + radius));
        float dy = Math.max(0, Math.max(inset + radius - y, y - bottom + radius));
        return radius - (float) Math.sqrt(dx * dx + dy * dy);
    }

    private static Drawable unsizedPatch(Texture texture, int left, int right, int top, int bottom) {
        NinePatchDrawable patch = new NinePatchDrawable(new NinePatch(texture, left, right, top, bottom));
        patch.setLeftWidth(0);
        patch.setRightWidth(0);
        patch.setTopHeight(0);
        patch.setBottomHeight(0);
        // Buttons choose their size from content and the cells that contain them.
        patch.setMinWidth(0);
        patch.setMinHeight(0);
        return patch;
    }

    private Texture patchTexture(int fillRgba, int borderRgba, float radius, boolean raised) {
        int size = 54;
        var fill = new Color(fillRgba);
        var border = new Color(borderRgba);
        var pixel = new Color();
        Pixmap pixmap = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        try {
            pixmap.setBlending(Pixmap.Blending.None);
            float center = size * .5f;
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    float cornerX = Math.max(0, Math.abs(x + .5f - center) - (center - radius - 1));
                    float cornerY = Math.max(0, Math.abs(y + .5f - center) - (center - radius - 1));
                    float distance = radius - (float) Math.sqrt(cornerX * cornerX + cornerY * cornerY);
                    pixel.set(border).lerp(fill, Math.clamp(distance - 1.4f, 0, 1));
                    if (raised && y > size - 8) {
                        pixel.mul(.69f, .68f, .78f, 1);
                    } else if (raised && y < 8) {
                        pixel.lerp(Color.WHITE, .16f);
                    }
                    pixel.a *= Math.clamp(distance + .5f, 0, 1);
                    pixmap.drawPixel(x, y, Color.rgba8888(pixel));
                }
            }
            return texture(pixmap);
        } finally {
            pixmap.dispose();
        }
    }

    private Drawable icon(boolean wardrobe) {
        Pixmap pixmap = new Pixmap(32, 32, Pixmap.Format.RGBA8888);
        try {
            pixmap.setColor(new Color(PLUM));
            if (wardrobe) {
                pixmap.fillRectangle(8, 7, 16, 20);
                pixmap.fillTriangle(9, 7, 2, 11, 6, 20);
                pixmap.fillTriangle(23, 7, 29, 11, 26, 20);
                pixmap.setBlending(Pixmap.Blending.None);
                pixmap.setColor(Color.CLEAR);
                pixmap.fillCircle(16, 6, 4);
            } else {
                pixmap.fillTriangle(8, 5, 8, 27, 26, 16);
                pixmap.fillCircle(8, 6, 1);
                pixmap.fillCircle(8, 26, 1);
            }
            return new TextureRegionDrawable(texture(pixmap));
        } finally {
            pixmap.dispose();
        }
    }

    private Drawable skinArtwork(Skin skin) {
        Pixmap image = new Pixmap(48, 48, Pixmap.Format.RGBA8888);
        try {
            for (int y = 4; y < 44; y++) {
                for (int x = 4; x < 44; x++) {
                    float dx = Math.max(0, Math.abs(x - 24) - 12);
                    float dy = Math.max(0, Math.abs(y - 24) - 12);
                    if (dx * dx + dy * dy > 61) {
                        continue;
                    }
                    int tone = switch (skin) {
                        case SOLID -> 0x70D8CBFF;
                        case STRIPED -> (x / 2 + y) / 7 % 2 == 0 ? 0xAC89DCFF : 0x5CD9C8FF;
                        case MOSAIC -> (x / 11 + y / 11) % 3 == 0 ? 0xDF956DFF
                                : ((x / 11 + y / 11) % 3 == 1 ? 0x8F77C1FF : 0x68C0ACFF);
                    };
                    if (dx * dx + dy * dy > 44) {
                        tone = 0xDFCFF0FF;
                    }
                    image.drawPixel(x, y, tone);
                }
            }
            return new TextureRegionDrawable(texture(image));
        } finally {
            image.dispose();
        }
    }

    private Drawable outfitArtwork(Outfit outfit) {
        Pixmap image = new Pixmap(48, 48, Pixmap.Format.RGBA8888);
        try {
            int trim = switch (outfit) {
                case MINER -> 0xFAC087FF;
                case SURVEYOR -> 0x7EE8D0FF;
                case GUARD -> 0xFF9CA9FF;
            };
            image.setColor(0xB59AD7FF);
            image.fillTriangle(10, 9, 2, 14, 8, 28);
            image.fillTriangle(38, 9, 46, 14, 40, 28);
            image.fillRectangle(10, 9, 28, 32);
            image.setColor(0x4A3568FF);
            image.fillTriangle(18, 9, 30, 9, 24, 17);
            image.setColor(trim);
            switch (outfit) {
                case MINER -> {
                    image.fillRectangle(11, 32, 26, 6);
                    image.fillRectangle(19, 17, 10, 10);
                }
                case SURVEYOR -> {
                    image.fillRectangle(15, 17, 8, 16);
                    image.fillRectangle(25, 21, 8, 12);
                }
                case GUARD -> {
                    image.fillTriangle(14, 18, 34, 18, 24, 35);
                    image.fillRectangle(14, 39, 20, 2);
                }
            }
            return new TextureRegionDrawable(texture(image));
        } finally {
            image.dispose();
        }
    }

    private Drawable helmetArtwork(Helmet helmet) {
        Pixmap image = new Pixmap(48, 48, Pixmap.Format.RGBA8888);
        try {
            image.setColor(0xB79CE0FF);
            image.fillCircle(24, 26, 16);
            image.setColor(0x52416BFF);
            image.fillRectangle(12, 26, 24, 8);
            switch (helmet) {
                case HEADLAMP -> {
                    image.setColor(0xFFE192FF);
                    image.fillCircle(24, 21, 5);
                }
                case CRYSTAL -> {
                    image.setColor(0xFB9AEAFF);
                    image.fillTriangle(15, 15, 22, 4, 28, 16);
                    image.fillTriangle(24, 17, 32, 8, 34, 17);
                }
                case HALO -> {
                    image.setColor(0x9BF6D7FF);
                    image.drawRectangle(9, 3, 30, 10);
                    image.drawRectangle(8, 4, 32, 8);
                }
            }
            return new TextureRegionDrawable(texture(image));
        } finally {
            image.dispose();
        }
    }

    private Drawable spotlight() {
        int size = 128;
        var pixel = new Color(0xAE8ED600);
        Pixmap pixmap = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        try {
            pixmap.setBlending(Pixmap.Blending.None);
            for (int y = 0; y < size; y++) {
                for (int x = 0; x < size; x++) {
                    float dx = (x + .5f) / size * 2 - 1;
                    float dy = (y + .5f) / size * 2 - 1;
                    float distance = (float) Math.sqrt(dx * dx + dy * dy);
                    float edge = Math.max(0, 1 - Math.abs(distance - .73f) * 34);
                    float glow = Math.max(0, 1 - distance);
                    pixel.a = glow * glow * .46f + edge * .19f;
                    pixmap.drawPixel(x, y, Color.rgba8888(pixel));
                }
            }
            return new TextureRegionDrawable(texture(pixmap));
        } finally {
            pixmap.dispose();
        }
    }

    private Texture texture(Pixmap pixels) {
        Texture texture = new Texture(pixels);
        texture.setFilter(TextureFilter.Linear, TextureFilter.Linear);
        textures.add(texture);
        return texture;
    }

    private static LabelStyle style(BitmapFont font, int rgba) {
        return new LabelStyle(font, new Color(rgba));
    }

    private BitmapFont font(String face, int size, boolean title) {
        var generator = new FreeTypeFontGenerator(Gdx.files.classpath("fonts/JetBrainsMono-" + face + ".ttf"));
        try {
            var settings = new FreeTypeFontGenerator.FreeTypeFontParameter();
            settings.size = size;
            settings.minFilter = TextureFilter.Linear;
            settings.magFilter = TextureFilter.Linear;
            if (title) {
                settings.borderWidth = 3;
                settings.borderColor = new Color(0x382344FF);
                settings.shadowOffsetY = 4;
                settings.shadowColor = new Color(0x211831CC);
            }
            BitmapFont font = generator.generateFont(settings);
            fonts.add(font);
            return font;
        } finally {
            generator.dispose();
        }
    }

    @Override
    public void dispose() {
        for (Texture texture : textures) {
            texture.dispose();
        }
        for (BitmapFont font : fonts) {
            font.dispose();
        }
    }
}
