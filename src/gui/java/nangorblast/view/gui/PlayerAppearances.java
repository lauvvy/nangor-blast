package nangorblast.view.gui;

import com.badlogic.gdx.Preferences;

/** Independent desktop wardrobe selections for the two local players. */
record PlayerAppearances(DeeperStyle playerOne, DeeperStyle playerTwo) {

    static final PlayerAppearances DEFAULT = new PlayerAppearances(DeeperStyle.DEFAULT, DeeperStyle.CO_OP);
    private static final String SECOND_PREFIX = "player2.";

    static PlayerAppearances load(Preferences preferences) {
        // Player 1 keeps the original preference keys.
        return new PlayerAppearances(DeeperStyle.load(preferences, "", DEFAULT.playerOne()),
                DeeperStyle.load(preferences, SECOND_PREFIX, DEFAULT.playerTwo()));
    }

    void save(Preferences preferences) {
        playerOne.writeTo(preferences, "");
        playerTwo.writeTo(preferences, SECOND_PREFIX);
        preferences.flush();
    }

    DeeperStyle forPlayer(boolean second) {
        return second ? playerTwo : playerOne;
    }

    PlayerAppearances withStyle(boolean second, DeeperStyle style) {
        return second ? new PlayerAppearances(playerOne, style) : new PlayerAppearances(style, playerTwo);
    }
}
