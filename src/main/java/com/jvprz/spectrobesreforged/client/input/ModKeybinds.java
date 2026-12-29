package com.jvprz.spectrobesreforged.client.input;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public final class ModKeybinds {

    private ModKeybinds() {}

    public static final String CATEGORY = "key.categories.spectrobesreforged";

    public static final KeyMapping RANGE_SCAN = new KeyMapping(
        "key.spectrobesreforged.range_scan",
        net.neoforged.neoforge.client.settings.KeyConflictContext.IN_GAME,
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_R,
        CATEGORY
    );
    public static final KeyMapping OPEN_PRIZMOD = new KeyMapping(
        "key.spectrobesreforged.open_prizmod",
        net.neoforged.neoforge.client.settings.KeyConflictContext.IN_GAME,
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_G,
        CATEGORY
    );
    public static final KeyMapping TEAM_PREVIOUS = new KeyMapping(
        "key.spectrobesreforged.team_previous",
        net.neoforged.neoforge.client.settings.KeyConflictContext.IN_GAME,
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_LEFT,
        CATEGORY
    );
    public static final KeyMapping TEAM_NEXT = new KeyMapping(
        "key.spectrobesreforged.team_next",
        net.neoforged.neoforge.client.settings.KeyConflictContext.IN_GAME,
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_RIGHT,
        CATEGORY
    );
    public static final KeyMapping TEAM_DEPLOY = new KeyMapping(
        "key.spectrobesreforged.team_deploy",
        net.neoforged.neoforge.client.settings.KeyConflictContext.IN_GAME,
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_V,
        CATEGORY
    );
    /** Sends out the selected team member (V toggles; this only sends out). */
    public static final KeyMapping TEAM_SEND_OUT = new KeyMapping(
        "key.spectrobesreforged.team_send_out",
        net.neoforged.neoforge.client.settings.KeyConflictContext.IN_GAME,
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_UP,
        CATEGORY
    );
    /** Calls back whichever team member is out, whatever is selected. */
    public static final KeyMapping TEAM_RECALL = new KeyMapping(
        "key.spectrobesreforged.team_recall",
        net.neoforged.neoforge.client.settings.KeyConflictContext.IN_GAME,
        InputConstants.Type.KEYSYM,
        GLFW.GLFW_KEY_DOWN,
        CATEGORY
    );
}
