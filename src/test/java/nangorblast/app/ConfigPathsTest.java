package nangorblast.app;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigPathsTest {

    @TempDir
    Path temporary;

    @Test
    void workingDirectoryConfigOverridesTheDistributionCopy() throws IOException {
        Path working = Files.createDirectories(temporary.resolve("project"));
        Path code = installJar();
        Path relative = Path.of("config", "maps", "red-mountain.txt");
        Files.createDirectories(working.resolve(relative).getParent());
        Files.writeString(working.resolve(relative), "P.X\n");
        assertEquals(working.resolve(relative), ConfigPaths.resolve(working, code, relative));
    }

    @Test
    void aJarInLibFindsItsDistributionConfigFromAnUnrelatedWorkingDirectory() throws IOException {
        Path code = installJar();
        Path working = Files.createDirectories(temporary.resolve("elsewhere"));
        Path relative = Path.of("config", "maps", "red-mountain.txt");
        Path expected = code.getParent().getParent().resolve(relative);
        Files.createDirectories(expected.getParent());
        Files.writeString(expected, "P.X\n");
        assertEquals(expected, ConfigPaths.resolve(working, code, relative));
        assertEquals(code.getParent().getParent().resolve("config/keybindings.properties"),
                ConfigPaths.resolve(working, code, Path.of("config", "keybindings.properties")));
    }

    @Test
    void compiledClassesKeepTheWorkingDirectoryPathForMissingFileErrors() throws IOException {
        Path code = Files.createDirectories(temporary.resolve("build/classes/java/main"));
        Path relative = Path.of("config", "maps", "red-mountain.txt");
        assertEquals(temporary.resolve(relative), ConfigPaths.resolve(temporary, code, relative));
    }

    private Path installJar() throws IOException {
        Path code = temporary.resolve("distribution/lib/nangor-blast.jar");
        Files.createDirectories(code.getParent());
        return Files.createFile(code);
    }
}
