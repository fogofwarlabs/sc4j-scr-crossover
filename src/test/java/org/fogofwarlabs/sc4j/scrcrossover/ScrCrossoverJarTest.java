package org.fogofwarlabs.sc4j.scrcrossover;

import org.fogofwarlabs.sc4j.base.identity.SessionIdentityMismatch;
import org.fogofwarlabs.sc4j.engine.mod.identity.ModContentDigestUtils;
import org.fogofwarlabs.sc4j.engine.mod.identity.ModIdentity;
import org.fogofwarlabs.sc4j.manifest.ManifestException;
import org.fogofwarlabs.sc4j.manifest.ModJar;
import org.fogofwarlabs.sc4j.manifest.ModManifest;
import org.fogofwarlabs.sc4j.manifest.ModManifestReader;
import org.fogofwarlabs.sc4j.manifest.settings.SettingDefinition;
import org.fogofwarlabs.sc4j.manifest.version.EngineVersion;
import org.fogofwarlabs.sc4j.scr.ScrMod;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.*;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

/**
 * Checks that the built jar of SC:R Crossover holds every entry of the SC:R mod jar, changes only its manifest and notices and adds only its own
 * classes, art sets and extension service files. Its manifest has its own id and name and keeps the SC:R mod's entry, engine and shared game folder
 * setting, and its mod identity differs from the SC:R mod's in the mod id.
 */
final class ScrCrossoverJarTest {
    private static final @NotNull String MOD_ID = "scr-crossover";

    private static final @NotNull String CROSSOVER_PACKAGE_FOLDER = "org/fogofwarlabs/sc4j/scrcrossover/";
    private static final @NotNull String ART_FOLDER = "third-party/";
    private static final @NotNull String SERVICES_FOLDER = "META-INF/services/org.fogofwarlabs.sc4j.scr.";
    /**
     * The entries of the SC:R mod jar that the crossover replaces: the notices and the manifest.
     */
    private static final @NotNull Set<@NotNull String> CHANGED_ENTRIES = Set.of("META-INF/NOTICE", "sc4j-mod.json");
    /**
     * The extension classes that each extension service file names, in the order of its lines. The order of the content extensions gives the
     * added unit types their ids.
     */
    private static final @NotNull Map<@NotNull String, @NotNull List<@NotNull String>> EXTENSION_CLASSES = Map.of(
            SERVICES_FOLDER + "game.extension.ScrContentExtension", List.of(ScrCrossoverUnityChanExtension.class.getName(),
                                                                            ScrCrossoverMyriarchExtension.class.getName(),
                                                                            ScrCrossoverValueExtension.class.getName()),
            SERVICES_FOLDER + "net.extension.ScrNetworkExtension", List.of(ScrCrossoverNetworkExtension.class.getName())
    );

    /**
     * Creates the identity the runtime computes for a jar of the SC:R mod or its clone with the supported installation, whose build is the
     * mod's identity data.
     */
    static @NotNull ModIdentity createIdentity(@NotNull Path jar) throws IOException, ManifestException {
        try (ModJar opened = ModJar.open(jar)) {
            return ModIdentity.create(EngineVersion.CURRENT, ModManifestReader.read(opened).getManifest(), ModContentDigestUtils.compute(opened),
                                      List.of(ScrMod.SUPPORTED_BUILD.getBytes(StandardCharsets.UTF_8)));
        }
    }

    private static @NotNull Map<@NotNull String, byte @NotNull []> readEntries(@NotNull Path jar) throws IOException {
        Map<String, byte[]> entries = new TreeMap<>();

        try (JarFile file = new JarFile(jar.toFile())) {
            for (JarEntry entry : file.stream().toList()) {
                if (entry.isDirectory()) {
                    continue;
                }

                try (InputStream input = file.getInputStream(entry)) {
                    entries.put(entry.getName(), input.readAllBytes());
                }
            }
        }

        return entries;
    }


    @Test
    void the_crossover_jar_is_the_sc_r_mod_with_another_manifest_and_the_own_classes_and_art() throws IOException {
        Map<String, byte[]> crossover = readEntries(ScrCrossoverTestResources.getModJar());
        Map<String, byte[]> scr = readEntries(ScrCrossoverTestResources.getScrModJar());
        Set<String> changed = new TreeSet<>();

        for (Map.Entry<String, byte[]> entry : scr.entrySet()) {
            Assertions.assertTrue(crossover.containsKey(entry.getKey()), entry.getKey());

            if (!Arrays.equals(entry.getValue(), crossover.get(entry.getKey()))) {
                changed.add(entry.getKey());
            }
        }

        crossover.keySet().removeAll(scr.keySet());

        Assertions.assertEquals(CHANGED_ENTRIES, changed);
        Assertions.assertTrue(crossover.keySet().stream().allMatch(name -> name.startsWith(CROSSOVER_PACKAGE_FOLDER) || name.startsWith(ART_FOLDER) ||
                                                                           EXTENSION_CLASSES.containsKey(name)),
                              crossover.keySet()::toString);
    }

    @Test
    void the_service_files_name_the_extensions_in_order() throws IOException {
        Map<String, byte[]> crossover = readEntries(ScrCrossoverTestResources.getModJar());

        for (Map.Entry<String, List<String>> services : EXTENSION_CLASSES.entrySet()) {
            byte[] contents = crossover.get(services.getKey());

            Assertions.assertNotNull(contents, services.getKey());
            Assertions.assertEquals(services.getValue(), new String(contents, StandardCharsets.UTF_8).lines().toList());
        }
    }

    @Test
    void the_crossover_manifest_has_its_own_id_and_the_sc_r_mod_entry_and_settings() throws ManifestException {
        ModManifest crossover = ModManifestReader.read(ScrCrossoverTestResources.getModJar()).getManifest();
        ModManifest scr = ModManifestReader.read(ScrCrossoverTestResources.getScrModJar()).getManifest();
        SettingDefinition<?> crossoverFolder = crossover.getSettings().findDefinition(ScrMod.GAME_FOLDER_SETTING);
        SettingDefinition<?> scrFolder = scr.getSettings().findDefinition(ScrMod.GAME_FOLDER_SETTING);

        Assertions.assertEquals(MOD_ID, crossover.getId());
        Assertions.assertNotEquals(scr.getId(), crossover.getId());
        Assertions.assertNotEquals(scr.getName().get("en"), crossover.getName().get("en"));
        Assertions.assertEquals(ScrMod.class.getName(), crossover.getEntry());
        Assertions.assertEquals(scr.getEngine(), crossover.getEngine());
        Assertions.assertNotNull(crossoverFolder);
        Assertions.assertNotNull(scrFolder);
        Assertions.assertNotNull(scrFolder.findSharedName());
        Assertions.assertEquals(scrFolder.findSharedName(), crossoverFolder.findSharedName());
        Assertions.assertNotNull(crossover.getSettings().findDefinition(ScrMod.LOCALE_SETTING));
    }

    @Test
    void the_crossover_identity_differs_from_the_sc_r_mod_identity_in_the_mod_id() throws IOException, ManifestException {
        ModIdentity crossover = createIdentity(ScrCrossoverTestResources.getModJar());
        ModIdentity scr = createIdentity(ScrCrossoverTestResources.getScrModJar());

        Assertions.assertEquals(SessionIdentityMismatch.MOD_ID, scr.findMismatch(crossover));
        Assertions.assertNotEquals(scr, crossover);
    }
}
