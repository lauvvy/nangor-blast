package nangorblast.view.gui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.scenes.scene2d.ui.Button.ButtonStyle;
import com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle;
import com.badlogic.gdx.scenes.scene2d.ui.Slider.SliderStyle;
import com.badlogic.gdx.scenes.scene2d.ui.TextField.TextFieldStyle;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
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
    private final BitmapFont small = font("Fredoka-Medium", 17, false);
    private final BitmapFont choice = font("Chewy-Regular", 20, false);
    private final BitmapFont body = font("Chewy-Regular", 23, false);
    private final BitmapFont large = font("Chewy-Regular", 32, false);
    private final BitmapFont display = font("Chewy-Regular", 54, true);
    private final BitmapFont code = font("JetBrainsMono-Regular", 15, false);

    final LabelStyle primaryText = style(body, PLUM);
    final LabelStyle primaryKey = style(small, PLUM);
    final LabelStyle action = style(body, INK);
    final LabelStyle option = style(small, INK);
    final LabelStyle choiceText = style(choice, INK);
    final LabelStyle muted = style(small, 0xCBBBDDFF);
    final LabelStyle warning = style(small, 0xFFC5B4FF);
    final LabelStyle section = style(small, LAVENDER);
    final LabelStyle heading = style(large, INK);
    final LabelStyle displayTitle = style(display, INK);
    final LabelStyle displayAccent = style(display, LAVENDER);
    final Drawable menu = PanelArt.plum(15, 15, 5.0f, this::texture);
    final Drawable modalShade = solid(0x140B21AF);
    final Drawable loadingCover = loadingVignette();
    final Drawable hero = PanelArt.raised(0x2F224BDD, 0xE0B7FAFF, 0xA369C4FF, 16, 16, 5.5f, this::texture);
    final Drawable heroCaption = PanelArt.plum(11, 6, 3.4f, this::texture);
    final Drawable primaryHint = panel(0x3A5C4931, 0x3A5C4948, 8, 11);
    final Drawable spotlight = spotlight();
    final Drawable playIcon = icon(false);
    final Drawable wardrobeIcon = icon(true);
    final Drawable wardrobeContents = raisedPanel(0x352542FF, 0xB893D0FF, 0x70528FFF, 10, 5);
    final Drawable mapGrid = PanelArt.raised(0x352749FF, 0x977DB1FF, 0x594172FF, 6, 3, 2.3f, this::texture);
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

    private ButtonStyle buttons(int base, int hover, int down, int edge, int focus, boolean prominent) {
        int radius = prominent ? 11 : 7;
        int depth = prominent ? 9 : 5;
        Drawable normal = raisedPanel(base, edge, down, radius, depth);
        Drawable selected = raisedPanel(hover, MINT, down, radius, depth + 1);
        ButtonStyle style = new ButtonStyle(normal, raisedPanel(down, focus, down, radius, 2), selected);
        style.over = raisedPanel(hover, edge, down, radius, depth);
        style.focused = raisedPanel(base, focus, down, radius, depth);
        style.checkedFocused = raisedPanel(hover, focus, down, radius, depth + 1);
        style.checkedOver = selected;
        style.unpressedOffsetY = prominent ? 4 : 3;
        style.checkedOffsetY = style.unpressedOffsetY;
        style.pressedOffsetY = -1;
        return style;
    }

    private TextFieldStyle hexInputStyle() {
        Drawable cursor = solid(INK);
        cursor.setMinWidth(2);
        TextFieldStyle style = new TextFieldStyle(code, new Color(INK), cursor,
                solid(0x7E599EFF), panel(0x261C38FF, 0x8C72AEFF, 8, 11));
        style.focusedBackground = panel(0x2D2142FF, FOCUS, 8, 11);
        return style;
    }

    private SliderStyle volumeSliderStyle() {
        Drawable track = panel(0x231734FF, 0x6B5288FF, 5, 7);
        track.setMinHeight(15);
        Drawable knob = raisedPanel(0x72D7CBFF, 0xC1FFF2FF, 0x529990FF, 6, 3);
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

    private Drawable loadingVignette() {
        int size = 64;
        Pixmap pixels = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        try {
            pixels.setBlending(Pixmap.Blending.None);
            for (int y = 0; y < size; y++) {
                float vertical = (2f * y + 1) / size - 1;
                for (int x = 0; x < size; x++) {
                    float horizontal = (2f * x + 1) / size - 1;
                    float edge = (horizontal * horizontal + vertical * vertical) * .5f;
                    int alpha = Math.round(255 * (.18f + .43f * edge));
                    pixels.drawPixel(x, y, 0x180F2C00 | alpha);
                }
            }
            return new TextureRegionDrawable(texture(pixels));
        } finally {
            pixels.dispose();
        }
    }

    private Drawable panel(int fill, int border, int radius, int inset) {
        return PanelArt.patch(patchTexture(fill, border, radius), inset, inset, inset, inset);
    }

    private Drawable raisedPanel(int faceRgba, int rimRgba, int sideRgba, int radius, int depth) {
        return PanelArt.raised(faceRgba, rimRgba, sideRgba, radius, depth, this::texture);
    }

    private Texture patchTexture(int fillRgba, int borderRgba, float radius) {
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
        var generator = new FreeTypeFontGenerator(Gdx.files.classpath("fonts/" + face + ".ttf"));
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
