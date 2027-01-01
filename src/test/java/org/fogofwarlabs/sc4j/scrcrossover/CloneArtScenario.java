package org.fogofwarlabs.sc4j.scrcrossover;

import org.fogofwarlabs.sc4j.base.file.LocalFolder;
import org.fogofwarlabs.sc4j.base.json.JsonReader;
import org.fogofwarlabs.sc4j.scr.core.test.TestWorkUtils;
import org.fogofwarlabs.sc4j.scr.data.format.image.GrpFile;
import org.fogofwarlabs.sc4j.scr.data.resource.ScrModFiles;
import org.fogofwarlabs.sc4j.scr.game.state.GameData;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Assertions;

import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Test code that runs inside the clone of SC:R Crossover ({@link CloneRunScenario}) and checks the SD frames of every art set. The crossover's
 * art file reader in the jar makes the frames from the installation's palettes.
 */
public final class CloneArtScenario {
    /**
     * The art sets of the crossover jar, the folders under {@code third-party/}.
     */
    private static final @NotNull List<@NotNull String> ART_SETS = List.of("unity-chan", "myriarch");
    /**
     * The crossover's graphics class in the jar, whose {@code createFiles} creates the art file reader.
     */
    private static final @NotNull String UNIT_GRAPHICS_CLASS = "org.fogofwarlabs.sc4j.scrcrossover.ScrCrossoverUnitGraphics";

    private static final int DIRECTIONS = 17;
    private static final int MAXIMUM_GRP_SIZE = 255;

    private static final int FIRST_TEAM_INDEX = 8;
    private static final int LAST_TEAM_INDEX = 15;
    private static final int FIRST_UNIT_INDEX = 16;
    private static final int BYTE_MASK = 0xFF;

    /**
     * Checks that the SD frames of every art set are made from the installation's palettes: one canvas of the set's canvas size (at most the
     * GRP limit) per frame of its animations, the unit's frames with team colour indices {@code 8..15} and shared unit colours only, and a
     * shadow in its shadow's frames.
     *
     * @param installation the StarCraft: Remastered installation
     * @throws Exception if the installation or the crossover's graphics cannot be read
     */
    public static void checkSdFrames(@NotNull Path installation) throws Exception {
        try (GameData gameData = GameData.loadFrom(LocalFolder.of(installation), TestWorkUtils.getCompute())) {
            ScrModFiles files = createFiles(gameData);

            for (String set : ART_SETS) {
                String graphics = "third-party/" + set + "/graphics/";
                int frameCount = readFrameSetCount(files.readFile(graphics + "animations.json")) * DIRECTIONS;
                GrpFile main = GrpFile.parse(files.readFile(graphics + "main.grp"));
                GrpFile shadow = GrpFile.parse(files.readFile(graphics + "shadow.grp"));
                Set<Integer> indices = new TreeSet<>();
                int shadowPixels = 0;

                Assertions.assertEquals(frameCount, main.getFrameCount(), set);
                Assertions.assertEquals(frameCount, shadow.getFrameCount(), set);
                Assertions.assertTrue(main.getWidth() <= MAXIMUM_GRP_SIZE && main.getWidth() == main.getHeight(), set);
                Assertions.assertEquals(main.getWidth(), shadow.getWidth(), set);

                for (int frame = 0; frame < frameCount; frame++) {
                    for (byte pixel : main.decodeFrame(frame).getPixels()) {
                        indices.add(pixel & BYTE_MASK);
                    }

                    for (byte pixel : shadow.decodeFrame(frame).getPixels()) {
                        shadowPixels += pixel == 0 ? 0 : 1;
                    }
                }

                Assertions.assertTrue(indices.stream().anyMatch(index -> index >= FIRST_TEAM_INDEX && index <= LAST_TEAM_INDEX), set + " " + indices);
                Assertions.assertTrue(indices.stream().allMatch(index -> index == 0 || index >= FIRST_TEAM_INDEX), set + " " + indices);
                Assertions.assertTrue(indices.stream().anyMatch(index -> index >= FIRST_UNIT_INDEX), set + " " + indices);
                Assertions.assertTrue(shadowPixels > 0, set);
            }
        }
    }

    /**
     * Creates the crossover's art file reader over the jar's files with the jar's {@code ScrCrossoverUnitGraphics.createFiles}.
     */
    private static @NotNull ScrModFiles createFiles(@NotNull GameData gameData) throws Exception {
        ClassLoader loader = CloneArtScenario.class.getClassLoader();

        try {
            return (ScrModFiles) Class.forName(UNIT_GRAPHICS_CLASS, true, loader).getMethod("createFiles", GameData.class).invoke(null, gameData);
        } catch (InvocationTargetException exception) {
            if (exception.getCause() instanceof Exception cause) {
                throw cause;
            }

            throw exception;
        }
    }

    private static int readFrameSetCount(byte @NotNull [] animations) throws IOException {
        Map<?, ?> root = Assertions.assertInstanceOf(Map.class, JsonReader.parse(animations));
        int frameSets = 0;

        for (Object animation : (List<?>) root.get("animations")) {
            frameSets += ((Long) ((Map<?, ?>) animation).get("frameCount")).intValue();
        }

        return frameSets;
    }

    private CloneArtScenario() {
    }
}
