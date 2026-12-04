package nangorblast.view.gui;

import com.badlogic.gdx.graphics.Pixmap;

/** The trophy and spent bomb drawn on the two result cards. */
final class ResultArt {
    private ResultArt() {
    }

    static Pixmap emblem(boolean won) {
        var pixels = new Pixmap(160, 160, Pixmap.Format.RGBA8888);
        pixels.setColor(won ? 0x8DF2CD45 : 0xE0A3DC40);
        pixels.drawCircle(80, 80, 67);
        pixels.setColor(won ? 0x8DF2CD21 : 0xE0A3DC20);
        pixels.fillCircle(80, 80, 59);
        if (won) {
            trophy(pixels);
        } else {
            spentBomb(pixels);
        }
        return pixels;
    }

    private static void trophy(Pixmap pixels) {
        pixels.setColor(0xAC634EFF);
        pixels.fillCircle(43, 66, 20);
        pixels.fillCircle(117, 66, 20);
        pixels.setColor(0xFFBD5EFF);
        pixels.fillCircle(43, 62, 18);
        pixels.fillCircle(117, 62, 18);
        pixels.setBlending(Pixmap.Blending.None);
        pixels.setColor(0);
        pixels.fillCircle(42, 62, 10);
        pixels.fillCircle(118, 62, 10);
        pixels.setBlending(Pixmap.Blending.SourceOver);

        pixels.setColor(0xC8794DFF);
        pixels.fillCircle(80, 75, 35);
        pixels.fillRectangle(45, 39, 71, 36);
        pixels.fillRectangle(73, 103, 15, 19);
        pixels.fillRectangle(55, 119, 51, 13);
        pixels.fillCircle(55, 125, 6);
        pixels.fillCircle(105, 125, 6);
        pixels.setColor(0xFFCD61FF);
        pixels.fillCircle(78, 73, 30);
        pixels.fillRectangle(48, 41, 61, 32);
        pixels.fillRectangle(75, 101, 8, 19);
        pixels.fillRectangle(54, 118, 49, 7);
        pixels.fillCircle(54, 121, 3);
        pixels.fillCircle(103, 121, 3);
        pixels.setColor(0xFFF0A5FF);
        pixels.fillRectangle(46, 36, 67, 9);
        pixels.fillCircle(46, 40, 4);
        pixels.fillCircle(112, 40, 4);
        pixels.fillRectangle(51, 49, 4, 20);
        pixels.setColor(0xCB794CFF);
        star(pixels, 80, 73, 19);
        pixels.setColor(0xFFFBE0FF);
        star(pixels, 79, 70, 16);
    }

    private static void spentBomb(Pixmap pixels) {
        pixels.setColor(0x292039FF);
        pixels.fillCircle(79, 88, 46);
        pixels.setColor(0x766397FF);
        pixels.fillCircle(77, 83, 43);
        pixels.setColor(0x9985B2FF);
        pixels.fillCircle(67, 71, 29);
        pixels.setColor(0x766397FF);
        pixels.fillCircle(79, 92, 34);
        pixels.setColor(0xC6B2DDFF);
        pixels.fillCircle(58, 59, 7);
        pixels.fillCircle(49, 67, 3);

        pixels.setColor(0xA87B9FFF);
        pixels.fillCircle(93, 43, 13);
        pixels.setColor(0x51395DFF);
        pixels.fillCircle(96, 45, 10);
        pixels.setColor(0xE9B097FF);
        pixels.fillTriangle(94, 41, 97, 29, 105, 31);
        pixels.fillTriangle(104, 34, 96, 29, 115, 20);
        pixels.fillCircle(114, 22, 3);
        pixels.setColor(0xF7BCA7FF);
        pixels.fillCircle(113, 16, 3);
        pixels.setColor(0xAC99C1A0);
        pixels.fillCircle(123, 10, 5);

        pixels.setColor(0x2B213CFF);
        pixels.fillRectangle(58, 80, 13, 4);
        pixels.fillRectangle(88, 80, 13, 4);
        pixels.fillCircle(64, 83, 3);
        pixels.fillCircle(94, 83, 3);
        pixels.fillCircle(79, 101, 5);
        pixels.setColor(0xE7A6B5FF);
        pixels.fillRectangle(51, 89, 10, 3);
        pixels.fillRectangle(97, 89, 10, 3);
    }

    private static void star(Pixmap pixels, int centerX, int centerY, int size) {
        for (int point = 0; point < 10; point++) {
            double angle = point * Math.PI / 5 - Math.PI / 2;
            double next = angle + Math.PI / 5;
            double radius = point % 2 == 0 ? size : size * .46;
            double nextRadius = point % 2 == 0 ? size * .46 : size;
            pixels.fillTriangle(centerX, centerY,
                    centerX + (int) Math.round(radius * Math.cos(angle)),
                    centerY + (int) Math.round(radius * Math.sin(angle)),
                    centerX + (int) Math.round(nextRadius * Math.cos(next)),
                    centerY + (int) Math.round(nextRadius * Math.sin(next)));
        }
    }
}
