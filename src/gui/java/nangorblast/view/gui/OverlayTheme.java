package nangorblast.view.gui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.Texture.TextureFilter;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.graphics.g2d.freetype.FreeTypeFontGenerator;
import com.badlogic.gdx.scenes.scene2d.ui.Button.ButtonStyle;
import com.badlogic.gdx.scenes.scene2d.ui.Label.LabelStyle;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Array;
import com.badlogic.gdx.utils.Disposable;
import java.util.EnumMap;
import java.util.Map;
import nangorblast.core.BombType;

/** Owns the fonts and shared drawables for the 3D game's Scene2D overlay. */
final class OverlayTheme implements Disposable {

    static final Color INK = new Color(0xF5EDE6FF);
    static final Color MUTED = new Color(0xC4AFA0FF);
    static final Color AMBER = new Color(0xFFC285FF);
    static final Color DANGER = new Color(0xFF7672FF);
    static final Color SUCCESS = new Color(0x91D997FF);
    static final Color VICTORY = new Color(0xBBF7D7FF);
    static final Color DEFEAT = new Color(0xFFC0B1FF);
    private final Array<Texture> textures = new Array<>();
    private final TextureRegionDrawable white = new TextureRegionDrawable(whitePixel());
    private final BitmapFont body = font("Chewy-Regular", 22);
    private final BitmapFont small = font("Fredoka-Medium", 17);
    private final BitmapFont value = font("Chewy-Regular", 30);
    private final BitmapFont heading = font("Chewy-Regular", 46);
    private final BitmapFont controlHelp = font("JetBrainsMono-Regular", 16);

    final LabelStyle title = new LabelStyle(heading, INK);
    final LabelStyle paragraph = new LabelStyle(body, INK);
    final LabelStyle helpText = new LabelStyle(controlHelp, INK);
    final LabelStyle compact = new LabelStyle(small, INK);
    final LabelStyle secondary = new LabelStyle(small, MUTED);
    final LabelStyle highlight = new LabelStyle(small, AMBER);
    final LabelStyle metric = new LabelStyle(value, INK);
    final LabelStyle guidePlayerOne = new LabelStyle(small, new Color(0x9DF3DFFF));
    final LabelStyle guidePlayerTwo = new LabelStyle(small, new Color(0xFFC5AAFF));
    final Drawable scrim = fill(0x130C1DBD);
    final Drawable hud = PanelArt.plum(11, 10, 4.3f, this::texture);
    final Drawable menu = PanelArt.plum(15, 18, 5.8f, this::texture);
    final Drawable pauseCard = PanelArt.plum(16, 26, 7.8f, this::texture);
    final Drawable rail = fill(0xF8A154FF);
    final Drawable menuLine = fill(0xF5EDE6FF);
    final Drawable guideMission = raised(0x2E314EFF, 0x8ADACEFF, 0x4A5A7EFF, 9, 4);
    final Drawable guideSection = raised(0x332643FF, 0x8B6EAAFF, 0x654A83FF, 8, 3);
    final Drawable guideKey = raised(0x345351FF, 0x9CE9D8FF, 0x3C7E78FF, 6, 3);
    final Drawable guideCoOpKey = raised(0x663A51FF, 0xF8B7A1FF, 0x945B73FF, 6, 3);
    final Drawable guideMenuKey = raised(0x493660FF, 0xAC8AD3FF, 0x70518FFF, 6, 3);
    final Drawable guideExit = new TextureRegionDrawable(exitIcon());
    final Drawable victoryBanner = raised(0x25454AFF, 0x81CDBCFF, 0x427774FF, 13, 6);
    final Drawable defeatBanner = raised(0x4F304AFF, 0xE6A2ABFF, 0x975D77FF, 13, 6);
    final Drawable resultTile = raised(0x342844FF, 0x9B7EB4FF, 0x665080FF, 10, 4);
    final Drawable victoryEmblem = resultIcon(true);
    final Drawable defeatEmblem = resultIcon(false);
    final Drawable resultSpark = resultParticle(true);
    final Drawable resultPuff = resultParticle(false);
    private final Map<BombType, Drawable> guideBombs = bombIcons();
    private final Texture heart = heartTexture(true);
    final Drawable fullHeart = new TextureRegionDrawable(heart);
    final TextureRegionDrawable leftHeart = heartHalf(0);
    final TextureRegionDrawable rightHeart = heartHalf(heart.getWidth() / 2);
    final Drawable emptyHeart = new TextureRegionDrawable(heartTexture(false));
    final ButtonStyle buttons = buttonStyle();
    final ButtonStyle pauseButton = pauseButtonStyle();
    final ButtonStyle victoryAction = resultButton(0x32655FFF, 0xB3F5DAFF, 0x488E82FF);
    final ButtonStyle defeatAction = resultButton(0x753E58FF, 0xFFD0B4FF, 0xBD7887FF);

    private ButtonStyle buttonStyle() {
        Drawable selected = PanelArt.raised(0x70465DFF, 0xFFD5ABFF, 0xC87D88FF, 9, 9, 4.8f, this::texture);
        ButtonStyle style = raisedButton(
                raised(0x3B2E4DFF, 0x9D85BAFF, 0x655182FF, 9, 5),
                raised(0x57364AFF, 0xDE9E8AFF, 0x956579FF, 9, 2), selected);
        style.over = raised(0x503C65FF, 0xC8ACE8FF, 0x7D5F9DFF, 9, 5);
        style.checkedOver = PanelArt.raised(0x7A5068FF, 0xFFE8C0FF, 0xD48C93FF, 9, 9, 4.8f, this::texture);
        style.checkedOffsetY = 5;
        return style;
    }

    private ButtonStyle pauseButtonStyle() {
        ButtonStyle style = raisedButton(
                raised(0x70465FFF, 0xFFC7A5FF, 0xAC6B81FF, 10, 6),
                raised(0x60394FFF, 0xF1AA93FF, 0x97617AFF, 10, 2), null);
        style.over = raised(0x81556CFF, 0xFFE2BDFF, 0xB6778CFF, 10, 6);
        return style;
    }

    private ButtonStyle resultButton(int face, int rim, int side) {
        Drawable active = raised(face, rim, side, 10, 7);
        ButtonStyle style = raisedButton(raised(face, side, side, 10, 5),
                raised(face, rim, side, 10, 2), active);
        style.over = active;
        style.checkedOver = active;
        return style;
    }

    private Drawable resultIcon(boolean won) {
        Pixmap pixels = ResultArt.emblem(won);
        try {
            return new TextureRegionDrawable(texture(pixels));
        } finally {
            pixels.dispose();
        }
    }

    private Drawable resultParticle(boolean sparkle) {
        var pixels = new Pixmap(24, 24, Pixmap.Format.RGBA8888);
        try {
            pixels.setColor(Color.WHITE);
            if (sparkle) {
                pixels.fillTriangle(12, 0, 15, 12, 9, 12);
                pixels.fillTriangle(12, 24, 15, 12, 9, 12);
                pixels.fillTriangle(0, 12, 12, 15, 12, 9);
                pixels.fillTriangle(24, 12, 12, 15, 12, 9);
            } else {
                pixels.fillCircle(12, 12, 9);
            }
            return new TextureRegionDrawable(texture(pixels));
        } finally {
            pixels.dispose();
        }
    }

    private static ButtonStyle raisedButton(Drawable up, Drawable down, Drawable checked) {
        ButtonStyle style = new ButtonStyle(up, down, checked);
        style.unpressedOffsetX = -1;
        style.unpressedOffsetY = 3;
        style.checkedOffsetX = -1;
        style.checkedOffsetY = 3;
        style.pressedOffsetY = -1;
        return style;
    }

    private Drawable raised(int face, int rim, int side, int radius, int depth) {
        return PanelArt.raised(face, rim, side, radius, depth, this::texture);
    }

    private Drawable fill(int rgba) {
        return white.tint(new Color(rgba));
    }

    private Texture whitePixel() {
        Pixmap pix = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        try {
            pix.setColor(Color.WHITE);
            pix.fill();
            return texture(pix);
        } finally {
            pix.dispose();
        }
    }

    Drawable guideBomb(BombType type) {
        return guideBombs.get(type);
    }

    private Texture exitIcon() {
        Pixmap pixels = new Pixmap(64, 64, Pixmap.Format.RGBA8888);
        try {
            pixels.setColor(0x243045FF);
            pixels.fillCircle(32, 32, 30);
            pixels.setColor(0x548E9FFF);
            pixels.fillCircle(29, 25, 16);
            pixels.fillRectangle(13, 25, 32, 27);
            pixels.setColor(0x152236FF);
            pixels.fillCircle(29, 25, 11);
            pixels.fillRectangle(18, 25, 22, 25);
            pixels.setColor(0xC1FFF0FF);
            pixels.fillRectangle(25, 33, 23, 4);
            pixels.fillTriangle(44, 26, 55, 35, 44, 44);
            return texture(pixels);
        } finally {
            pixels.dispose();
        }
    }

    private Map<BombType, Drawable> bombIcons() {
        var icons = new EnumMap<BombType, Drawable>(BombType.class);
        icons.put(BombType.NORMAL, bombIcon(17, 0xFFE094FF, false));
        icons.put(BombType.PUMPED, bombIcon(21, 0xFFAA81FF, false));
        icons.put(BombType.REMOTE, bombIcon(17, 0x9AECEFFF, true));
        return icons;
    }

    private Drawable bombIcon(int radius, int accent, boolean remote) {
        Pixmap pixels = new Pixmap(64, 64, Pixmap.Format.RGBA8888);
        try {
            pixels.setColor(0x1D1730FF);
            pixels.fillCircle(32, 36, 27);
            pixels.setColor(accent);
            pixels.fillCircle(31, 38, radius + 2);
            pixels.setColor(0x35284DFF);
            pixels.fillCircle(31, 38, radius);
            pixels.setColor(accent);
            pixels.fillCircle(23, 31, 4);
            if (remote) {
                pixels.fillRectangle(29, 11, 4, 13);
                pixels.fillCircle(31, 10, 5);
                pixels.fillRectangle(35, 40, 8, 5);
            } else {
                pixels.drawLine(32, 22, 39, 14);
                pixels.fillCircle(39, 13, 5);
            }
            return new TextureRegionDrawable(texture(pixels));
        } finally {
            pixels.dispose();
        }
    }

    private Texture heartTexture(boolean filled) {
        int size = 64;
        int rim = filled ? 0xC94454FF : 0x9B6570FF;
        int center = filled ? 0xFF6874FF : 0x382628FF;
        int highlight = filled ? 0xFF9C9CFF : center;
        Pixmap pix = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        try {
            for (int row = 0; row < size; row++) {
                double y = 1.36 - 2.44 * (row + 0.5) / size;
                for (int col = 0; col < size; col++) {
                    double x = 2.44 * (col + 0.5) / size - 1.22;
                    if (insideHeart(x, y)) {
                        int color = rim;
                        if (insideHeart(x / 0.83, y / 0.83)) {
                            color = y > 0.55 ? highlight : center;
                        }
                        pix.drawPixel(col, row, color);
                    }
                }
            }
            return texture(pix);
        } finally {
            pix.dispose();
        }
    }

    private TextureRegionDrawable heartHalf(int left) {
        return new TextureRegionDrawable(new TextureRegion(heart, left, 0, heart.getWidth() / 2, heart.getHeight()));
    }

    private static boolean insideHeart(double x, double y) {
        double curve = x * x + y * y - 1;
        return curve * curve * curve <= x * x * y * y * y;
    }

    private Texture texture(Pixmap pixels) {
        Texture texture = new Texture(pixels);
        texture.setFilter(TextureFilter.Linear, TextureFilter.Linear);
        textures.add(texture);
        return texture;
    }

    private static BitmapFont font(String face, int size) {
        FreeTypeFontGenerator generator = new FreeTypeFontGenerator(
                Gdx.files.classpath("fonts/" + face + ".ttf"));
        try {
            var params = new FreeTypeFontGenerator.FreeTypeFontParameter();
            params.size = size;
            params.minFilter = TextureFilter.Linear;
            params.magFilter = TextureFilter.Linear;
            return generator.generateFont(params);
        } finally {
            generator.dispose();
        }
    }

    @Override
    public void dispose() {
        controlHelp.dispose();
        heading.dispose();
        value.dispose();
        small.dispose();
        body.dispose();
        for (Texture texture : textures) {
            texture.dispose();
        }
    }
}
