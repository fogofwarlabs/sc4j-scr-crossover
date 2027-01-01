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
import org.fogofwarlabs.sc4j.scrcrossover.clone.CloneOverlay;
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
 * Checks that the built jar of SC:R Crossover holds every entry of the SC:R mod jar and differs only in its own classes, art sets, extension
 * service files, NOTICE and overlay files. Its manifest has its own id and name and keeps the SC:R mod's entry, engine and shared game folder
 * setting, and its mod identity differs from the SC:R mod's in the mod id.
 */
final class ScrCrossoverJarTest {
    private static final @NotNull String MOD_ID = "scr-crossover";

    private static final @NotNull String RESOURCES_FOLDER = "/src/main/resources/";
    private static final @NotNull String SOURCES_FOLDER = "/src/main/java/";
    private static final @NotNull String SOURCE_SUFFIX = ".java";
    private static final @NotNull String CLASS_SUFFIX = ".class";
    private static final @NotNull String NESTED_CLASS_SEPARATOR = "$";

    private static final @NotNull String CROSSOVER_PACKAGE_FOLDER = "org/fogofwarlabs/sc4j/scrcrossover/";
    private static final @NotNull String ART_FOLDER = "third-party/";
    /**
     * The extension class that each extension service file names.
     */
    private static final @NotNull Map<@NotNull String, @NotNull String> EXTENSION_CLASSES = Map.of(
            "META-INF/services/org.fogofwarlabs.sc4j.scr.game.extension.ScrContentExtension",
            "org.fogofwarlabs.sc4j.scrcrossover.ScrCrossoverContentExtension",
            "META-INF/services/org.fogofwarlabs.sc4j.scr.net.extension.ScrNetworkExtension",
            "org.fogofwarlabs.sc4j.scrcrossover.ScrCrossoverNetworkExtension"
    );
    private static final @NotNull String NOTICE_ENTRY = "META-INF/NOTICE";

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

    /**
     * Lists the jar entries of the overlay files: a resource as its entry, a source as the entry of its class.
     */
    private static @NotNull List<@NotNull String> getOverlayEntries() throws IOException {
        List<String> overlaid = new ArrayList<>();

        for (String path : CloneOverlay.listPaths(ScrCrossoverTestResources.getOverlay())) {
            int resources = path.indexOf(RESOURCES_FOLDER);
            int sources = path.indexOf(SOURCES_FOLDER);

            if (resources > 0) {
                overlaid.add(path.substring(resources + RESOURCES_FOLDER.length()));
            } else {
                Assertions.assertTrue(sources > 0 && path.endsWith(SOURCE_SUFFIX), () -> "the overlay holds a main source or resource: " + path);

                overlaid.add(path.substring(sources + SOURCES_FOLDER.length(), path.length() - SOURCE_SUFFIX.length()) + CLASS_SUFFIX);
            }
        }

        return overlaid;
    }

    /**
     * @return {@code true} if the entry is an overlay entry or a nested class of an overlay source, {@code false} otherwise
     */
    private static boolean isOverlaid(@NotNull List<@NotNull String> overlaid, @NotNull String name) {
        for (String entry : overlaid) {
            if (name.equals(entry) ||
                entry.endsWith(CLASS_SUFFIX) &&
                name.startsWith(entry.substring(0, entry.length() - CLASS_SUFFIX.length()) + NESTED_CLASS_SEPARATOR)) {
                return true;
            }
        }

        return false;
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
    void the_crossover_jar_holds_the_sc_r_mod_entries_and_differs_only_in_the_overlay() throws IOException {
        Map<String, byte[]> crossover = readEntries(ScrCrossoverTestResources.getModJar());
        Map<String, byte[]> scr = readEntries(ScrCrossoverTestResources.getScrModJar());
        List<String> overlaid = getOverlayEntries();
        List<String> changed = new ArrayList<>();

        Assertions.assertTrue(crossover.keySet().containsAll(scr.keySet()), "the crossover jar holds every entry of the SC:R mod jar");

        for (Map.Entry<String, String> service : EXTENSION_CLASSES.entrySet()) {
            Assertions.assertEquals(service.getValue(), new String(crossover.get(service.getKey()), StandardCharsets.UTF_8).strip());
        }

        for (String name : crossover.keySet()) {
            Assertions.assertTrue(scr.containsKey(name) || name.startsWith(CROSSOVER_PACKAGE_FOLDER) || name.startsWith(ART_FOLDER) ||
                                  EXTENSION_CLASSES.containsKey(name) || isOverlaid(overlaid, name),
                                  () -> "an entry beyond the SC:R mod: " + name);
        }

        for (Map.Entry<String, byte[]> entry : scr.entrySet()) {
            if (!entry.getKey().equals(NOTICE_ENTRY) && !Arrays.equals(entry.getValue(), crossover.get(entry.getKey()))) {
                changed.add(entry.getKey());
            }
        }

        for (String name : changed) {
            Assertions.assertTrue(isOverlaid(overlaid, name), () -> "an entry the overlay does not replace differs: " + name);
        }

        for (String name : overlaid) {
            Assertions.assertTrue(changed.contains(name) || !scr.containsKey(name) && crossover.containsKey(name),
                                  () -> "an entry of the overlay is unchanged or missing: " + name);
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
