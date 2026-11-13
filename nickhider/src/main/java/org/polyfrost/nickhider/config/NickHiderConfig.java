package org.polyfrost.nickhider.config;

import org.polyfrost.oneconfig.api.config.v1.Config;
import org.polyfrost.oneconfig.api.config.v1.Config.Category;
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch;
import org.polyfrost.oneconfig.api.config.v1.annotations.Text;

/** Nick Hider's OneConfig v1 settings, grouped to mirror the supplied screenshots. */
public final class NickHiderConfig extends Config {
    public static final NickHiderConfig INSTANCE = new NickHiderConfig();

    @Switch(title = "Hide Names", category = "Name Hiding", subcategory = "General")
    public static boolean hideNames = true;

    @Switch(title = "Hide Other Names", category = "Name Hiding", subcategory = "General")
    public static boolean hideOtherNames = false;

    @Switch(title = "Hide Your Name", category = "Name Hiding", subcategory = "General")
    public static boolean hideYourName = true;

    @Text(title = "Custom Name", category = "Name Hiding", subcategory = "General",
            placeholder = "Enter replacement name")
    public static String customName = "TenshiiKillorhAHa";

    @Text(title = "Prefix And Suffix", category = "Name Hiding", subcategory = "General",
            placeholder = "Use prefix|suffix")
    public static String prefixAndSuffix = "";

    @Switch(title = "Hide Skins", category = "Skin Hiding", subcategory = "General")
    public static boolean hideSkins = true;

    @Switch(title = "Hide NPC Skins", category = "Skin Hiding", subcategory = "General")
    public static boolean hideNpcSkins = false;

    @Switch(title = "Use Own Skin For All", category = "Skin Hiding", subcategory = "General")
    public static boolean useOwnSkinForAll = false;

    @Switch(title = "Use Real Skin For Self", category = "Skin Hiding", subcategory = "General")
    public static boolean useRealSkinForSelf = true;

    @Switch(title = "Hide Hypixel Lobby ID", category = "Other", subcategory = "General")
    public static boolean hideHypixelLobbyId = true;

    private NickHiderConfig() {
        super("nickhider.json", "Nick Hider", Category.OTHER);
    }
}
