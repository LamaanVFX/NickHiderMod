package org.polyfrost.nickhider.config;

import org.polyfrost.nickhider.util.SkinPolicy;
import org.polyfrost.oneconfig.api.config.v1.Config;
import org.polyfrost.oneconfig.api.config.v1.Config.Category;
import org.polyfrost.oneconfig.api.config.v1.annotations.Button;
import org.polyfrost.oneconfig.api.config.v1.annotations.MasterToggle;
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch;
import org.polyfrost.oneconfig.api.config.v1.annotations.Text;
import org.polyfrost.oneconfig.api.config.v1.annotations.TextList;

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

    /**
     * Remap entries are stored as two parallel lists. Entries at the same index form one pair:
     * remapRealNames[i] is the real IGN and remapReplacements[i] is the nickname to replace.
     */
    @TextList(title = "Real IGN",
            description = "The actual Minecraft username to display. Pair entries by row position with Replacement.",
            category = "Remap", subcategory = "Mappings", placeholder = "Enter real IGN",
            addText = "Add Entry", fullWidth = false, reorderable = false)
    public static String[] remapRealNames = new String[0];

    @TextList(title = "Replacement",
            description = "The nick or alias to replace with the Real IGN at the same row position.",
            category = "Remap", subcategory = "Mappings", placeholder = "Enter replacement",
            addText = "Add Entry", fullWidth = false, reorderable = false)
    public static String[] remapReplacements = new String[0];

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
