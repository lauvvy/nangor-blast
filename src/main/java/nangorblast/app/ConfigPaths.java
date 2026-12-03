package nangorblast.app;

import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Finds editable config files in the working directory or the installed distribution. */
final class ConfigPaths {

    private ConfigPaths() {
    }

    static Path file(String first, String... more) {
        Path relative = Path.of("config").resolve(Path.of(first, more));
        Path working = Path.of("").toAbsolutePath();
        try {
            Path code = Path.of(ConfigPaths.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            return resolve(working, code, relative);
        } catch (URISyntaxException ex) {
            return working.resolve(relative);
        }
    }

    static Path resolve(Path working, Path code, Path relative) {
        Path override = working.resolve(relative);
        if (Files.isRegularFile(override)) {
            return override;
        }
        Path parent = code.getParent();
        if (Files.isRegularFile(code) && parent != null && parent.getFileName().toString().equals("lib")) {
            return parent.getParent().resolve(relative);
        }
        return override; // Keep a clear missing-file error when running compiled classes.
    }
}
