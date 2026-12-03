package nangorblast.view.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.backends.lwjgl3.Lwjgl3Preferences;
import com.badlogic.gdx.files.FileHandle;
import java.nio.file.Path;
import nangorblast.view.gui.DeeperStyle.Helmet;
import nangorblast.view.gui.DeeperStyle.Outfit;
import nangorblast.view.gui.DeeperStyle.Skin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PlayerAppearancesTest {

    @TempDir
    Path directory;

    @Test
    void retainsLegacyPlayerOneWardrobeAndStartsPlayerTwoWithTheCoOpLook() {
        Preferences legacy = preferences();
        legacy.putString("palette", "MINT");
        legacy.putString("skin", "GUARD");
        legacy.putString("helmet", "HALO");
        legacy.flush();

        PlayerAppearances loaded = PlayerAppearances.load(preferences());
        assertEquals(new DeeperStyle(0x64E793, Skin.SOLID, Outfit.GUARD, Helmet.HALO), loaded.playerOne());
        assertEquals(DeeperStyle.CO_OP, loaded.playerTwo());
    }

    @Test
    void savesAndReloadsTwoIndependentlyEditedWardrobes() {
        DeeperStyle first = new DeeperStyle(0xDA619E, Skin.MOSAIC, Outfit.SURVEYOR, Helmet.CRYSTAL);
        DeeperStyle second = new DeeperStyle(0x18A475, Skin.STRIPED, Outfit.GUARD, Helmet.HALO);
        PlayerAppearances editingSecond = PlayerAppearances.DEFAULT.withStyle(true, second);
        assertEquals(DeeperStyle.DEFAULT, editingSecond.playerOne());
        PlayerAppearances both = editingSecond.withStyle(false, first);
        both.save(preferences());

        Preferences reopened = preferences();
        PlayerAppearances loaded = PlayerAppearances.load(reopened);
        assertEquals(first, loaded.forPlayer(false));
        assertEquals(second, loaded.forPlayer(true));
        assertEquals(first.rgb(), reopened.getInteger("rgb"));
    }

    private Preferences preferences() {
        return new Lwjgl3Preferences(new FileHandle(directory.resolve("appearance.xml").toFile()));
    }
}
