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
import com.badlogic.gdx.utils.Disposable;

/** Owns the fonts and shared drawables for the 3D game's Scene2D overlay. */
final class OverlayTheme implements Disposable {

    static final Color INK = new Color(0xF5EDE6FF);
    static final Color MUTED = new Color(0xC4AFA0FF);
    static final Color AMBER = new Color(0xFFC285FF);
    static final Color DANGER = new Color(0xFF7672FF);
    static final Color SUCCESS = new Color(0x91D997FF);
    private final Texture pixel = whitePixel();
    private final TextureRegionDrawable white = new TextureRegionDrawable(new TextureRegion(pixel));
    private final Texture fullHeartTexture = heartTexture(true);
    private final Texture emptyHeartTexture = heartTexture(false);
    private final BitmapFont body = font("Regular", 20);
    private final BitmapFont small = font("Regular", 16);
    private final BitmapFont value = font("Bold", 27);
    private final BitmapFont heading = font("Bold", 42);

    final LabelStyle title = new LabelStyle(heading, INK);
    final LabelStyle paragraph = new LabelStyle(body, INK);
    final LabelStyle helpText = new LabelStyle(small, INK);
    final LabelStyle secondary = new LabelStyle(small, MUTED);
    final LabelStyle highlight = new LabelStyle(small, AMBER);
    final LabelStyle metric = new LabelStyle(value, INK);
    final Drawable scrim = fill(0x100B0BCD);
    final Drawable surface = fill(0x241916FC);
    final Drawable outline = fill(0x66483AFF);
    final Drawable rail = fill(0xF8A154FF);
    final Drawable menuLine = fill(0xF5EDE6FF);
    final Drawable fullHeart = new TextureRegionDrawable(new TextureRegion(fullHeartTexture));
    final Drawable emptyHeart = new TextureRegionDrawable(new TextureRegion(emptyHeartTexture));
    final ButtonStyle buttons = buttonStyle();
    final ButtonStyle pauseButton = pauseButtonStyle();

    private ButtonStyle buttonStyle() {
        ButtonStyle style = new ButtonStyle(fill(0x32231FFF), fill(0x73432CFF), fill(0x573829FF));
        style.over = fill(0x4B332AFF);
        style.checkedOver = fill(0x684432FF);
        return style;
    }

    private ButtonStyle pauseButtonStyle() {
        ButtonStyle style = new ButtonStyle(fill(0x714631FF), fill(0xA26642FF), null);
        style.over = fill(0x8C563AFF);
        style.pressedOffsetY = -1;
        return style;
    }

    private Drawable fill(int rgba) {
        return white.tint(new Color(rgba));
    }

    private static Texture whitePixel() {
        Pixmap pix = new Pixmap(1, 1, Pixmap.Format.RGBA8888);
        try {
            pix.setColor(Color.WHITE);
            pix.fill();
            return new Texture(pix);
        } finally {
            pix.dispose();
        }
    }

    private static Texture heartTexture(boolean filled) {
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
            Texture texture = new Texture(pix);
            texture.setFilter(TextureFilter.Linear, TextureFilter.Linear);
            return texture;
        } finally {
            pix.dispose();
        }
    }

    private static boolean insideHeart(double x, double y) {
        double curve = x * x + y * y - 1;
        return curve * curve * curve <= x * x * y * y * y;
    }

    private static BitmapFont font(String face, int size) {
        FreeTypeFontGenerator generator = new FreeTypeFontGenerator(
                Gdx.files.classpath("fonts/JetBrainsMono-" + face + ".ttf"));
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
        heading.dispose();
        value.dispose();
        small.dispose();
        body.dispose();
        emptyHeartTexture.dispose();
        fullHeartTexture.dispose();
        pixel.dispose();
    }
}
