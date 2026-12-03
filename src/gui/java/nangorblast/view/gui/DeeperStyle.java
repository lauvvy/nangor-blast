package nangorblast.view.gui;

import com.badlogic.gdx.Preferences;
import java.util.HexFormat;
import java.util.Objects;

/** A player's suit color, skin pattern, outfit, and helmet accessory. */
record DeeperStyle(int rgb, Skin skin, Outfit outfit, Helmet helmet) {

    static final int DEFAULT_RGB = 0x4FC3F7;
    static final DeeperStyle DEFAULT = new DeeperStyle(DEFAULT_RGB, Skin.SOLID, Outfit.MINER, Helmet.HEADLAMP);
    static final DeeperStyle CO_OP = new DeeperStyle(0xFFB74D, Skin.STRIPED, Outfit.SURVEYOR, Helmet.CRYSTAL);

    private static final int MAX_RGB = 0xFFFFFF;
    private static final String RGB_KEY = "rgb";
    private static final String PALETTE_KEY = "palette";
    private static final String SKIN_KEY = "skin";
    private static final String OUTFIT_KEY = "outfit";
    private static final String HELMET_KEY = "helmet";
    private static final HexFormat HEX = HexFormat.of().withUpperCase();

    DeeperStyle {
        if (!isRgb(rgb)) {
            throw new IllegalArgumentException("Suit color must be a 24-bit RGB value");
        }
        Objects.requireNonNull(skin, "skin");
        Objects.requireNonNull(outfit, "outfit");
        Objects.requireNonNull(helmet, "helmet");
    }

    static DeeperStyle load(Preferences preferences, String prefix, DeeperStyle defaults) {
        String skinKey = prefix + SKIN_KEY;
        Outfit legacyOutfit = read(preferences, skinKey, defaults.outfit());
        return new DeeperStyle(readRgb(preferences, prefix, defaults.rgb()),
                read(preferences, skinKey, defaults.skin()),
                read(preferences, prefix + OUTFIT_KEY, legacyOutfit),
                read(preferences, prefix + HELMET_KEY, defaults.helmet()));
    }

    void writeTo(Preferences preferences, String prefix) {
        preferences.putInteger(prefix + RGB_KEY, rgb);
        preferences.putString(prefix + SKIN_KEY, skin.name());
        preferences.putString(prefix + OUTFIT_KEY, outfit.name());
        preferences.putString(prefix + HELMET_KEY, helmet.name());
        preferences.remove(prefix + PALETTE_KEY);
    }

    String colorLabel() {
        return "#" + HEX.toHexDigits(rgb, 6);
    }

    int dimRgb() {
        int red = Math.round((rgb >>> 16) * .56f);
        int green = Math.round((rgb >>> 8 & 0xFF) * .56f);
        int blue = Math.round((rgb & 0xFF) * .56f);
        return red << 16 | green << 8 | blue;
    }

    private static boolean isRgb(int rgb) {
        return rgb >= 0 && rgb <= MAX_RGB;
    }

    private static int readRgb(Preferences preferences, String prefix, int defaultRgb) {
        try {
            int color = preferences.getInteger(prefix + RGB_KEY, -1);
            if (isRgb(color)) {
                return color;
            }
        } catch (IllegalArgumentException | ClassCastException exception) {
            // A malformed RGB entry can still have a valid legacy palette.
        }
        Object palette = preferences.get().get(prefix + PALETTE_KEY);
        return palette instanceof String legacy ? switch (legacy) {
            case "SKY" -> DEFAULT_RGB;
            case "EMBER" -> 0xFF9D49;
            case "MINT" -> 0x64E793;
            case "BLOSSOM" -> 0xF77FBC;
            default -> defaultRgb;
        } : defaultRgb;
    }

    private static <E extends Enum<E>> E read(Preferences preferences, String key, E fallback) {
        Object saved = preferences.get().get(key);
        if (saved instanceof String value) {
            try {
                return Enum.valueOf(fallback.getDeclaringClass(), value);
            } catch (IllegalArgumentException exception) {
                return fallback;
            }
        }
        return fallback;
    }

    enum Skin {
        SOLID("Solid"),
        STRIPED("Striped"),
        MOSAIC("Mosaic");

        private final String label;

        Skin(String label) {
            this.label = label;
        }

        String label() {
            return label;
        }
    }

    enum Outfit {
        MINER("Miner"),
        SURVEYOR("Surveyor"),
        GUARD("Guard");

        private final String label;

        Outfit(String label) {
            this.label = label;
        }

        String label() {
            return label;
        }
    }

    enum Helmet {
        HEADLAMP("Headlamp"),
        CRYSTAL("Amethyst"),
        HALO("Glow Ring");

        private final String label;

        Helmet(String label) {
            this.label = label;
        }

        String label() {
            return label;
        }
    }
}
