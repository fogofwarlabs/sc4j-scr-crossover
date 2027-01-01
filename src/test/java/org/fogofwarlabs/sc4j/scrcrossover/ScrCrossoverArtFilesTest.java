package org.fogofwarlabs.sc4j.scrcrossover;

import org.fogofwarlabs.sc4j.scr.core.test.ExternalInput;
import org.fogofwarlabs.sc4j.scr.core.test.RequiresInstallation;
import org.junit.jupiter.api.Test;

/**
 * Checks inside the clone that the SD frames of every art set of SC:R Crossover are made from the installation's palettes
 * ({@link CloneArtScenario}).
 */
@RequiresInstallation
final class ScrCrossoverArtFilesTest {
    @Test
    void the_sd_frames_of_every_art_set_are_made_from_the_installed_palettes() throws Exception {
        try (CloneRunScenario clone = new CloneRunScenario()) {
            clone.call(CloneArtScenario.class.getName(), "checkSdFrames", ExternalInput.INSTALLATION.getPath());
        }
    }
}
