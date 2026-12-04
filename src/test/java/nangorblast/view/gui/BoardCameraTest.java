package nangorblast.view.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.badlogic.gdx.graphics.PerspectiveCamera;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.GdxNativesLoader;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BoardCameraTest {

    @BeforeAll
    static void loadCameraMath() {
        GdxNativesLoader.load();
    }

    @Test
    void keepsRowsLevelWithNearbyTilesWiderThanDistantTiles() {
        PerspectiveCamera camera = new PerspectiveCamera();
        BoardCamera.fit(camera, 14, 10, 1100, 760);

        Vector3 frontLeft = new Vector3(0, 0, 10).prj(camera.combined);
        Vector3 frontRight = new Vector3(14, 0, 10).prj(camera.combined);
        Vector3 backLeft = new Vector3(0, 0, 0).prj(camera.combined);
        Vector3 backRight = new Vector3(14, 0, 0).prj(camera.combined);

        assertEquals(frontLeft.y, frontRight.y, .0001f);
        assertEquals(backLeft.y, backRight.y, .0001f);
        assertTrue(backLeft.y > frontLeft.y);
        assertTrue(frontRight.x - frontLeft.x > backRight.x - backLeft.x);
    }

    @ParameterizedTest
    @CsvSource({"1100, 760", "1600, 420", "420, 920"})
    void framesEveryCornerOfTheStage(int width, int height) {
        PerspectiveCamera camera = new PerspectiveCamera();
        BoardCamera.fit(camera, 14, 10, width, height);
        float margin = BoardCamera.SIDE_MARGIN;
        for (float x : new float[] {-margin, 14 + margin}) {
            for (float y : new float[] {BoardCamera.MIN_Y, BoardCamera.MAX_Y}) {
                for (float z : new float[] {-margin, 10 + margin}) {
                    Vector3 clipped = new Vector3(x, y, z).prj(camera.combined);
                    assertTrue(Math.abs(clipped.x) < 1 && Math.abs(clipped.y) < 1 && Math.abs(clipped.z) < 1,
                            () -> "Stage corner clipped at " + width + "×" + height + ": " + clipped);
                }
            }
        }
    }
}
