package org.fogofwarlabs.sc4j.scrcrossover;

import org.fogofwarlabs.sc4j.scr.game.extension.ScrSimulationExtension;
import org.fogofwarlabs.sc4j.scr.net.extension.ScrNetworkExtension;
import org.fogofwarlabs.sc4j.scr.net.lan.LanLobby;
import org.jetbrains.annotations.NotNull;

/**
 * Gives the LAN lobbies of SC:R Crossover their own join version ({@link #JOIN_VERSION}): LAN hosts of the SC:R mod and of StarCraft: Remastered
 * refuse its joiners, and its hosts refuse theirs. The crossover's jar names it in
 * {@code META-INF/services/org.fogofwarlabs.sc4j.scr.net.extension.ScrNetworkExtension}.
 */
public final class ScrCrossoverNetworkExtension implements ScrNetworkExtension {
    /**
     * The LAN join version of SC:R Crossover. Mods with the same version see each other's LAN games, so the number changes whenever the added
     * units or their values change.
     */
    public static final int JOIN_VERSION = 0xD005;

    /**
     * Creates a {@link ScrCrossoverNetworkExtension} instance.
     */
    public ScrCrossoverNetworkExtension() {
    }

    /**
     * Finds the LAN join version of the mod: a host refuses a joiner of another version ({@link LanLobby#JOIN_VERSION}). A mod with a simulation
     * extension ({@link ScrSimulationExtension}) or a start countdown ({@link #findStartCountdownSteps()}) gives a version of its own. The method
     * is called once, when the first lobby opens.
     *
     * @return {@link #JOIN_VERSION}
     */
    @Override
    public @NotNull Integer findJoinVersion() {
        return JOIN_VERSION;
    }
}
