package dev.bpmaterials;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Client config: config/bpmaterials-client.toml. Never synced with the server. */
public final class Config {
    private Config() {
    }

    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue ENABLED;
    public static final ModConfigSpec.IntValue REFRESH_SECONDS;
    public static final ModConfigSpec.BooleanValue HIDE_MATERIAL_LIST_CHUNK_LINES;
    public static final ModConfigSpec.BooleanValue HUD_SHOW_ALL;
    public static final ModConfigSpec.DoubleValue HUD_MIN_SCALE;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        ENABLED = b.comment("Count items inside carried Sophisticated Backpacks in the Forgematica material list.")
                .define("enabled", true);
        REFRESH_SECONDS = b.comment(
                        "While the material list (screen or HUD) is in use, ask the server for a backpack's contents",
                        "at most once every this many seconds. Contents older than twice this are shown as maybe out of date.")
                .defineInRange("refreshSeconds", 15, 5, 300);
        HIDE_MATERIAL_LIST_CHUNK_LINES = b.comment(
                        "Hide the \"Material List, remaining chunks (N)\" lines on the info HUD.",
                        "Blocks in those unloaded chunks are still not in the list until you get near them.")
                .define("hideMaterialListChunkLines", true);
        HUD_SHOW_ALL = b.comment(
                        "Material list HUD: show every missing item (ignoring Forgematica's materialListHudMaxLines),",
                        "shrinking the text below materialListHudScale when needed so the list fits the screen.")
                .define("hudShowAll", true);
        HUD_MIN_SCALE = b.comment("Smallest text scale the HUD shrinks to. If the list still doesn't fit, the extra lines are cut.")
                .defineInRange("hudMinScale", 0.4, 0.1, 1.0);
        SPEC = b.build();
    }
}
