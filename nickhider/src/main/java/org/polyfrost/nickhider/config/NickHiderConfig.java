package org.polyfrost.nickhider.config;

import org.polyfrost.nickhider.util.SkinPolicy;
import org.polyfrost.oneconfig.api.config.v1.Config;
import org.polyfrost.oneconfig.api.config.v1.Config.Category;
import org.polyfrost.oneconfig.api.config.v1.annotations.Button;
import org.polyfrost.oneconfig.api.config.v1.annotations.Include;
import org.polyfrost.oneconfig.api.config.v1.annotations.MasterToggle;
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch;
import org.polyfrost.oneconfig.api.config.v1.annotations.Text;

/** Nick Hider's OneConfig v1 settings, grouped to mirror the supplied UI. */
public final class NickHiderConfig extends Config {
    public static final NickHiderConfig INSTANCE = new NickHiderConfig();

    /** OneConfig's RShift mod-card master switch. */
    @MasterToggle
    public static boolean enabled = true;

    @Switch(title = "Hide Names", category = "Name Hiding", subcategory = "General")
    public static boolean hideNames = true;

    @Switch(title = "Hide Other Names", category = "Name Hiding", subcategory = "General")
    public static boolean hideOtherNames = false;

    @Switch(title = "Hide Your Name", category = "Name Hiding", subcategory = "General")
    public static boolean hideYourName = true;

    @Text(title = "Custom Name", category = "Name Hiding", subcategory = "General",
            placeholder = "Enter replacement name")
    public static String customName = "";

    @Text(title = "Prefix", category = "Name Hiding", subcategory = "Prefix And Suffix",
            placeholder = "Optional prefix")
    public static String prefix = "";

    @Text(title = "Suffix", category = "Name Hiding", subcategory = "Prefix And Suffix",
            placeholder = "Optional suffix")
    public static String suffix = "";

    /** Legacy backing fields retained as hidden settings so existing mappings migrate safely. */
    @Include
    public static String[] remapRealNames = new String[0];

    @Include
    public static String[] remapReplacements = new String[0];

    /** One editable row stores a real IGN and its replacement nick together. */
    @RemapEntriesOption(
            title = "Remap Entries",
            description = "Map a replacement nick to the real IGN shown in chat, tab and Mellow.",
            category = "Remap",
            subcategory = "Mappings"
    )
    public static String[] remapEntries = new String[0];

    /** Convert configs created by the earlier separate-list layout into paired entries. */
    public static void migrateLegacyRemaps() {
        if (remapEntries != null && remapEntries.length > 0) return;

        int realCount = remapRealNames == null ? 0 : remapRealNames.length;
        int replacementCount = remapReplacements == null ? 0 : remapReplacements.length;
        int count = Math.max(realCount, replacementCount);
        if (count == 0) return;

        String separator = String.valueOf((char) 31);
        String[] migrated = new String[count];
        for (int i = 0; i < count; i++) {
            String real = i < realCount && remapRealNames[i] != null ? remapRealNames[i] : "";
            String replacement = i < replacementCount && remapReplacements[i] != null
                    ? remapReplacements[i] : "";
            migrated[i] = real + separator + replacement;
        }
        remapEntries = migrated;
        INSTANCE.save();
    }

    @Switch(title = "Hide Skins", category = "Skin Hiding", subcategory = "General")
    public static boolean hideSkins = true;

    @Switch(title = "Hide NPC Skins", category = "Skin Hiding", subcategory = "General")
    public static boolean hideNpcSkins = false;

    @Switch(title = "Use Own Skin For All", category = "Skin Hiding", subcategory = "General")
    public static boolean useOwnSkinForAll = false;

    @Switch(title = "Use Real Skin For Self", category = "Skin Hiding", subcategory = "General")
    public static boolean useRealSkinForSelf = true;

    /**
     * This button is the only entry in the restored Other category. Clicking it selects the
     * current logged-in account's skin as the shared active skin until Swap is clicked again.
     */
    @Button(
            title = "Active Skin",
            description = "Load the current account's skin as Nick Hider's shared skin. Join a world before swapping.",
            category = "Other",
            subcategory = "General",
            text = "Swap"
    )
    public static void swapSkin() {
        SkinPolicy.swapToCurrentAccount();
    }

    private NickHiderConfig() {
        super("nickhider.json", "Nick Hider", Category.OTHER);
    }
}
