package org.fogofwarlabs.sc4j.scrcrossover;

import org.fogofwarlabs.sc4j.scr.content.ScrUnitIds;
import org.fogofwarlabs.sc4j.scr.content.ScrWeaponIds;
import org.fogofwarlabs.sc4j.scr.data.format.dat.DatTable;
import org.fogofwarlabs.sc4j.scr.data.format.dat.UnitsDat;
import org.fogofwarlabs.sc4j.scr.data.format.dat.WeaponsDat;
import org.fogofwarlabs.sc4j.scr.data.type.ScrUnitTypeView;
import org.fogofwarlabs.sc4j.scr.game.extension.ScrContentExtension;
import org.fogofwarlabs.sc4j.scr.game.state.GameData;
import org.jetbrains.annotations.NotNull;

/**
 * Writes the unit and weapon values of SC:R Crossover into every game's own tables, as changed DAT files would hold them: the Terran Marine costs
 * {@value #MARINE_MINERAL_COST} minerals and trains in {@value #MARINE_BUILD_TIME} game frames, and its Gauss Rifle deals
 * {@value #GAUSS_RIFLE_DAMAGE} damage. Every other value stays the installation's.
 */
public final class ScrCrossoverValueExtension implements ScrContentExtension {
    /**
     * The Terran Marine's mineral cost in SC:R Crossover.
     */
    public static final int MARINE_MINERAL_COST = 45;
    /**
     * The Terran Marine's build time in SC:R Crossover, in game frames.
     */
    public static final int MARINE_BUILD_TIME = 300;
    /**
     * The base damage of the Gauss Rifle in SC:R Crossover.
     */
    public static final int GAUSS_RIFLE_DAMAGE = 7;

    /**
     * Creates a {@link ScrCrossoverValueExtension} instance.
     */
    public ScrCrossoverValueExtension() {
    }

    /**
     * Extends a game's own tables right after the game is created over its copy of the installed tables, before a Use Map Settings map
     * writes its unit, upgrade and technology settings; such a map's own values replace the values written here. Every game passes here: a
     * live game, a replay and the game a saved game is loaded into. The values written here also hold for the data a saved game does not
     * hold, such as the sightless mark of a unit type ({@link ScrUnitTypeView#setSightless}).
     *
     * @param game the game's own data
     */
    @Override
    public void extendGameData(@NotNull GameData game) {
        DatTable units = game.getUnits();

        units.set(UnitsDat.MINERAL_COST, ScrUnitIds.TERRAN_MARINE, MARINE_MINERAL_COST);
        units.set(UnitsDat.BUILD_TIME, ScrUnitIds.TERRAN_MARINE, MARINE_BUILD_TIME);

        game.getWeapons().set(WeaponsDat.DAMAGE_AMOUNT, ScrWeaponIds.GAUSS_RIFLE, GAUSS_RIFLE_DAMAGE);
    }
}
