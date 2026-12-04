package nangorblast.view.gui;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.HdpiUtils;
import com.badlogic.gdx.graphics.glutils.ShaderProgram;
import com.badlogic.gdx.utils.Disposable;
import java.util.Random;

/** Draws the landscape and its motion behind both the arena and the menus. */
final class QuarryBackdrop implements Disposable {

    private static final String VERTEX_SHADER = """
            attribute vec4 a_position;
            attribute vec4 a_color;
            attribute vec2 a_texCoord0;
            uniform mat4 u_projTrans;
            varying vec4 v_color;
            varying vec2 v_uv;

            void main() {
                v_color = a_color;
                v_color.a *= 255.0 / 254.0;
                v_uv = a_texCoord0;
                gl_Position = u_projTrans * a_position;
            }
            """;

    private static final String LAVA_SHADER = """
            #ifdef GL_ES
            precision mediump float;
            #endif
            uniform sampler2D u_texture;
            uniform float u_time;
            varying vec4 v_color;
            varying vec2 v_uv;

            float lavaMask(vec3 color) {
                return smoothstep(0.14, 0.36, color.g - color.b)
                    * smoothstep(0.27, 0.59, color.r - color.b)
                    * smoothstep(0.54, 0.81, color.r);
            }

            void main() {
                vec3 color = texture2D(u_texture, v_uv).rgb;
                float heat = lavaMask(color);
                if (heat > 0.001) {
                    // The image's texture coordinates increase toward the bottom.
                    float current = sin(v_uv.y * 111.0 - u_time * 3.8 + sin(v_uv.x * 34.0));
                    vec2 offset = vec2(0.0012 * current, 0.0038 * (1.0 + current));
                    vec3 upstream = texture2D(u_texture, v_uv - offset).rgb;
                    color = mix(color, upstream, 0.32 * heat * lavaMask(upstream));
                    float streak = pow(0.5 + 0.5 * sin(v_uv.y * 162.0 - u_time * 4.7
                        + sin(v_uv.x * 71.0)), 3.0);
                    color += heat * streak * vec3(0.20, 0.13, 0.035);
                }
                gl_FragColor = vec4(color * v_color.rgb, v_color.a);
            }
            """;

    private final ShaderProgram lava = createLavaShader();
    private final SpriteBatch batch = new SpriteBatch();
    private final Texture landscape = landscape();
    private final Texture spark = spark();
    private final Ember[] embers = embers();

    void draw(int width, int height, double seconds) {
        draw(width, height, seconds, 1, 1);
    }

    void draw(int width, int height, double seconds, float opacity, float zoom) {
        HdpiUtils.glViewport(0, 0, width, height);
        batch.getProjectionMatrix().setToOrtho2D(0, 0, width, height);
        batch.setShader(lava);
        batch.begin();
        lava.setUniformf("u_time", (float) seconds);
        batch.setColor(.93f, .93f, .95f, opacity);
        float scale = zoom * Math.max((float) width / landscape.getWidth(), (float) height / landscape.getHeight());
        float fittedWidth = landscape.getWidth() * scale;
        float fittedHeight = landscape.getHeight() * scale;
        float portrait = Math.clamp((1 - (float) width / height) * 2.5f, 0, 1);
        float horizontalAnchor = .5f - .42f * portrait;
        batch.draw(landscape, (width - fittedWidth) * horizontalAnchor, (height - fittedHeight) * .5f,
                fittedWidth, fittedHeight);
        batch.setShader(null);
        drawEmbers(width, height, seconds, opacity);
        batch.end();
    }

    private void drawEmbers(int width, int height, double seconds, float opacity) {
        float scale = Math.max(.65f, Math.min(width, height) / 760f);
        for (Ember ember : embers) {
            double elapsed = seconds / ember.period() + ember.offset();
            float life = (float) (elapsed - Math.floor(elapsed));
            float heightFraction = ember.y() + life * ember.rise();
            float sway = .022f * (float) Math.sin(life * Math.PI * 2 + ember.offset() * 7);
            float size = ember.size() * scale * (1 - .32f * life);
            float glow = .85f * (float) Math.sin(Math.PI * life);
            batch.setColor(1, .61f, .31f, opacity * glow);
            batch.draw(spark, (ember.x() + sway) * width - size * .5f, heightFraction * height, size, size);
        }
        batch.setColor(Color.WHITE);
    }

    private static Ember[] embers() {
        Random random = new Random(6087);
        Ember[] result = new Ember[30];
        for (int index = 0; index < result.length; index++) {
            float side = .028f + .25f * random.nextFloat();
            float x = index % 2 == 0 ? side : 1 - side;
            result[index] = new Ember(x, .08f + .35f * random.nextFloat(), .27f + .37f * random.nextFloat(),
                    9 + 15 * random.nextFloat(), 3.1f + 2.9f * random.nextFloat(), random.nextFloat());
        }
        return result;
    }

    private static ShaderProgram createLavaShader() {
        ShaderProgram shader = new ShaderProgram(VERTEX_SHADER, LAVA_SHADER);
        if (!shader.isCompiled()) {
            String log = shader.getLog();
            shader.dispose();
            throw new IllegalStateException("Red Mountain backdrop shader: " + log);
        }
        return shader;
    }

    private static Texture landscape() {
        Texture texture = new Texture(Gdx.files.classpath("art/red-mountain-backdrop.png"));
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        return texture;
    }

    private static Texture spark() {
        int size = 32;
        Pixmap pixels = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        try {
            pixels.setBlending(Pixmap.Blending.None);
            for (int row = 0; row < size; row++) {
                float y = (2f * row + 1) / size - 1;
                for (int col = 0; col < size; col++) {
                    float x = (2f * col + 1) / size - 1;
                    float falloff = Math.max(0, 1 - x * x - y * y);
                    int alpha = Math.round(255 * falloff * falloff * falloff);
                    pixels.drawPixel(col, row, 0xFFFFFF00 | alpha);
                }
            }
            Texture texture = new Texture(pixels);
            texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
            return texture;
        } finally {
            pixels.dispose();
        }
    }

    @Override
    public void dispose() {
        batch.dispose();
        lava.dispose();
        landscape.dispose();
        spark.dispose();
    }

    private record Ember(float x, float y, float rise, float size, float period, float offset) {
    }
}
