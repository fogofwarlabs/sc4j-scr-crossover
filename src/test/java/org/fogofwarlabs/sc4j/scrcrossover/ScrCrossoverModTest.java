package org.fogofwarlabs.sc4j.scrcrossover;

import org.fogofwarlabs.sc4j.base.log.RollingLogFile;
import org.fogofwarlabs.sc4j.engine.mod.identity.ModIdentity;
import org.fogofwarlabs.sc4j.install.InstallLayout;
import org.fogofwarlabs.sc4j.manifest.ManifestException;
import org.fogofwarlabs.sc4j.manifest.ModManifestReader;
import org.fogofwarlabs.sc4j.manifest.settings.value.SettingValuesFile;
import org.fogofwarlabs.sc4j.runtime.link.RuntimeExitCode;
import org.fogofwarlabs.sc4j.runtime.session.RuntimeSession;
import org.fogofwarlabs.sc4j.scr.core.test.ExternalInput;
import org.fogofwarlabs.sc4j.scr.core.test.RequiresInstallation;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

/**
 * Checks that the runtime loads SC:R Crossover with the StarCraft: Remastered installation through the whole mod sequence to a mod identity of
 * its own, beside the SC:R mod in an install with one saved StarCraft: Remastered folder.
 */
@RequiresInstallation
final class ScrCrossoverModTest {
    private static final @NotNull String CROSSOVER_ID = "scr-crossover";
    private static final @NotNull String SCR_ID = "scr";

    private static final @NotNull String SHARED_GAME_FOLDER = "starcraft-remastered";

    /**
     * A headless task that no mod registers.
     */
    private static final @NotNull String MISSING_TASK = "missing-task";

    /**
     * Runs the runtime with a mod jar of the install and a headless task the mod does not have. The run ends after the mod identity, when the
     * runtime refuses the unknown task.
     *
     * @return the runtime's log of the run
     */
    private static @NotNull String load(@NotNull InstallLayout install, @NotNull String modId, @NotNull Path jar) throws IOException, ManifestException {
        Path installed = install.getModsDirectory().resolve(modId + ".jar");

        Assertions.assertEquals(modId, ModManifestReader.read(jar).getManifest().getId());

        Files.copy(jar, installed);

        RuntimeExitCode exitCode = RuntimeSession.run(new String[]{"--install", install.getRoot().toString(), "--mod", installed.toString(),
                                                                   "--allow", "read-folder=" + ExternalInput.INSTALLATION.getPath(),
                                                                   "--task", MISSING_TASK});
        String log = Files.readString(install.getModLayout(modId).getLogDirectory().resolve(RollingLogFile.FILE_NAME), StandardCharsets.UTF_8);

        Assertions.assertEquals(RuntimeExitCode.MOD_FAILURE, exitCode, log);
        Assertions.assertTrue(log.contains("has no task " + MISSING_TASK), log);

        return log;
    }

    private static @NotNull InstallLayout createInstall(@NotNull Path root) throws IOException {
        InstallLayout install = InstallLayout.of(root);

        Files.createDirectories(install.getModsDirectory());
        new SettingValuesFile(install.getSharedSettingsFile()).write(Map.of(SHARED_GAME_FOLDER, ExternalInput.INSTALLATION.getPath().toString()));

        return install;
    }


    @Test
    void the_runtime_loads_the_crossover_headless_with_its_own_identity(@TempDir @NotNull Path directory) throws IOException, ManifestException {
        InstallLayout install = createInstall(directory);
        String crossoverLog = load(install, CROSSOVER_ID, ScrCrossoverTestResources.getModJar());
        String scrLog = load(install, SCR_ID, ScrCrossoverTestResources.getScrModJar());
        ModIdentity crossover = ScrCrossoverJarTest.createIdentity(ScrCrossoverTestResources.getModJar());
        ModIdentity scr = ScrCrossoverJarTest.createIdentity(ScrCrossoverTestResources.getScrModJar());

        String gameLine = "SC:R INSTALLATION: " + ExternalInput.INSTALLATION.getPath() + " (build";

        Assertions.assertTrue(crossoverLog.contains(gameLine), crossoverLog);
        Assertions.assertTrue(scrLog.contains(gameLine), scrLog);
        Assertions.assertTrue(crossoverLog.contains("IDENTITY: " + crossover.describe()), crossoverLog);
        Assertions.assertTrue(scrLog.contains("IDENTITY: " + scr.describe()), scrLog);
        Assertions.assertNotEquals(scr.describe(), crossover.describe());
        Assertions.assertTrue(Files.isDirectory(install.getModLayout(CROSSOVER_ID).getStorageDirectory()));
    }
}
