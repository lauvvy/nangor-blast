package nangorblast.view.gui;

import com.badlogic.gdx.scenes.scene2d.ui.Image;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import com.badlogic.gdx.utils.Align;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import nangorblast.core.BombType;
import nangorblast.input.Action;
import nangorblast.input.Command;
import nangorblast.input.KeyBindings;

/** The desktop play guide, built from the same key bindings the game uses. */
final class HowToPlayGuide extends Table {

    private static final float KEY_HEIGHT = 23;
    private static final float DIRECTION_WIDTH = 25;
    private static final float PLAYER_WIDTH = 87;
    private static final float SECTION_GAP = 10;
    private final KeyBindings bindings;
    private final OverlayTheme theme;

    HowToPlayGuide(KeyBindings bindings, OverlayTheme theme) {
        this.bindings = bindings;
        this.theme = theme;
        setName("how-to-play-guide");
        add(mission()).growX().padBottom(SECTION_GAP).row();

        Table details = new Table();
        details.add(controls()).uniformX().grow().padRight(SECTION_GAP);
        details.add(bombTypes()).uniformX().grow();
        add(details).growX().padBottom(SECTION_GAP).row();

        var tip = new Label("Hades is vulnerable for 4s after Heavy Punch or Spin Attack.", theme.highlight);
        tip.setWrap(true);
        add(tip).left().growX().pad(0, 5, 8, 5).row();
        add(shortcuts()).growX().row();
    }

    private Table mission() {
        Table banner = new Table();
        banner.setBackground(theme.guideMission);
        banner.pad(8, 14, 11, 12);
        banner.add(new Image(theme.guideExit)).size(48).padRight(12);
        Table text = new Table();
        text.add(new Label("Reach the exit", theme.paragraph)).left().row();
        var goal = new Label("Defeat every enemy and Hades to open it. Dodge lava and blasts.", theme.compact);
        goal.setWrap(true);
        text.add(goal).left().growX();
        banner.add(text).growX();
        return banner;
    }

    private Table controls() {
        Table section = section();
        section.add(heading("Controls")).growX().left();
        section.add(playerLabel("P1", theme.guidePlayerOne)).width(PLAYER_WIDTH);
        section.add(playerLabel("P2", theme.guidePlayerTwo)).width(PLAYER_WIDTH).row();
        section.add(new Label("Move", theme.compact)).left();
        section.add(directionPad(0)).padBottom(4);
        section.add(directionPad(1)).padBottom(4).row();
        controlRow(section, "Place bomb", Action.PLACE_BOMB);
        controlRow(section, "Kick", Action.KICK);
        controlRow(section, "Detonate", Action.DETONATE);
        return section;
    }

    private Table directionPad(int player) {
        Table arrows = new Table();
        arrows.add().width(DIRECTION_WIDTH);
        direction(arrows, player, Action.MOVE_UP);
        arrows.add().width(DIRECTION_WIDTH).row();
        direction(arrows, player, Action.MOVE_LEFT);
        direction(arrows, player, Action.MOVE_DOWN);
        direction(arrows, player, Action.MOVE_RIGHT);
        return arrows;
    }

    private void direction(Table pad, int player, Action action) {
        pad.add(keycap(key(player, action), player, DIRECTION_WIDTH))
                .size(DIRECTION_WIDTH, KEY_HEIGHT).pad(1);
    }

    private void controlRow(Table section, String label, Action action) {
        section.add(new Label(label, theme.compact)).left().padRight(5).padBottom(3);
        Table first = new Table();
        first.add(keycap(key(0, action), 0, 54)).minWidth(DIRECTION_WIDTH).height(KEY_HEIGHT);
        if (action == Action.PLACE_BOMB) {
            var primary = bindings.keysFor(new Command(0, action));
            if (primary.size() > 1) {
                first.add(keycap(formatKey(primary.get(1)), 0, 48))
                        .minWidth(DIRECTION_WIDTH).height(KEY_HEIGHT).padLeft(3);
            }
        }
        section.add(first).padBottom(3);
        section.add(keycap(key(1, action), 1, 54)).minWidth(DIRECTION_WIDTH).height(KEY_HEIGHT).padBottom(3).row();
    }

    private Table bombTypes() {
        Table section = section();
        section.add(heading("Bomb types")).colspan(2).growX().left();
        section.add(playerLabel("P1", theme.guidePlayerOne)).width(42);
        section.add(playerLabel("P2", theme.guidePlayerTwo)).width(42).row();
        bombRow(section, BombType.NORMAL, Action.SELECT_NORMAL, "Normal", "Standard blast");
        bombRow(section, BombType.PUMPED, Action.SELECT_PUMPED, "Pumped", "Wider blast");
        bombRow(section, BombType.REMOTE, Action.SELECT_REMOTE, "Remote", "Needs detonator");
        return section;
    }

    private void bombRow(Table section, BombType type, Action action, String label, String detail) {
        section.add(new Image(theme.guideBomb(type))).size(35).padRight(6).padBottom(5);
        Table text = new Table();
        text.add(heading(label)).left().row();
        var note = new Label(detail, theme.secondary);
        note.setFontScale(.91f);
        note.setWrap(true);
        text.add(note).left().growX();
        section.add(text).growX().padBottom(5);
        section.add(keycap(key(0, action), 0, 38)).minWidth(DIRECTION_WIDTH).height(KEY_HEIGHT).padBottom(5);
        section.add(keycap(key(1, action), 1, 38)).minWidth(DIRECTION_WIDTH).height(KEY_HEIGHT).padBottom(5).row();
    }

    private Table shortcuts() {
        Table strip = section();
        strip.add(shortcut("Browse", Action.MOVE_UP, Action.MOVE_DOWN)).expandX();
        strip.add(shortcut("Select", Action.CONFIRM)).expandX();
        strip.add(shortcut("Back", Action.BACK)).expandX();
        strip.add(shortcut("Pick item", Action.CHOICE_1, Action.CHOICE_2, Action.CHOICE_3)).expandX();
        var pauseKeys = bindings.keysFor(new Command(0, Action.PAUSE)).stream()
                .limit(2).map(HowToPlayGuide::formatKey).toList();
        strip.add(shortcut("Pause", 42, pauseKeys)).expandX();
        return strip;
    }

    private Table shortcut(String label, Action... actions) {
        return shortcut(label, actions.length > 1 ? 26 : 74,
                Arrays.stream(actions).map(action -> key(0, action)).toList());
    }

    private Table shortcut(String label, float keyWidth, List<String> keys) {
        Table item = new Table();
        for (String key : keys) {
            item.add(keycap(key, -1, keyWidth)).minWidth(DIRECTION_WIDTH).height(KEY_HEIGHT).padRight(2);
        }
        var caption = new Label(label, theme.compact);
        caption.setFontScale(.86f);
        item.add(caption).padLeft(3);
        return item;
    }

    private Label heading(String text) {
        var label = new Label(text, theme.paragraph);
        label.setFontScale(.84f);
        return label;
    }

    private static Label playerLabel(String text, Label.LabelStyle style) {
        var label = new Label(text, style);
        label.setAlignment(Align.center);
        return label;
    }

    private Table section() {
        Table section = new Table();
        section.setBackground(theme.guideSection);
        section.pad(7, 11, 10, 11);
        section.top().left();
        return section;
    }

    private Table keycap(String text, int player, float maxWidth) {
        Table cap = new Table();
        cap.setBackground(switch (player) {
            case 0 -> theme.guideKey;
            case 1 -> theme.guideCoOpKey;
            default -> theme.guideMenuKey;
        });
        cap.pad(0, 5, 3, 5);
        var label = new Label(text, theme.helpText);
        label.setFontScale(Math.min(1, (maxWidth - 10) / label.getPrefWidth()));
        cap.add(label);
        return cap;
    }

    private String key(int player, Action action) {
        var keys = bindings.keysFor(new Command(player, action));
        return keys.isEmpty() ? "-" : formatKey(keys.getFirst());
    }

    private static String formatKey(String key) {
        if (key.equals("ESCAPE")) return "Esc";
        return key.length() == 1 ? key.toUpperCase(Locale.ROOT)
                : key.charAt(0) + key.substring(1).toLowerCase(Locale.ROOT);
    }
}
