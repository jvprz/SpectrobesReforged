package com.jvprz.spectrobesreforged.common.feature.spectrobe.data;

/**
 * Keys this mod writes into entities' persistent data. Their values are save data: changing one would make
 * existing worlds lose track of their Spectrobes, so a key may be renamed here but its string must stay.
 */
public final class SaveKeys {

    /** On a Spectrobe entity: the id of the Prizmod entry it stands for. */
    public static final String SPECTROBE_ID = "SpectrobeId";
    /** On a Spectrobe entity: the player whose Prizmod it belongs to. */
    public static final String PRIZMOD_OWNER = "PrizmodOwner";
    /** On a Spectrobe entity: it is its owner's Child companion, out of the Prizmod. */
    public static final String PRIZMOD_BABY = "PrizmodBaby";
    /** On a player: the team member fighting out of the Prizmod (named after the first fighter, Spikan). */
    public static final String DEPLOYED_FIGHTER = "SpikanMob";
    /** On a player: the team slot chosen to fight. */
    public static final String ACTIVE_MEMBER = "SpectrobesActiveSpikan";

    private SaveKeys() {}
}
