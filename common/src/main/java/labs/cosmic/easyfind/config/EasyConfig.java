package labs.cosmic.easyfind.config;

import dev.isxander.yacl3.config.v2.api.ConfigClassHandler;
import dev.isxander.yacl3.config.v2.api.SerialEntry;
import dev.isxander.yacl3.config.v2.api.serializer.GsonConfigSerializerBuilder;
import dev.isxander.yacl3.platform.YACLPlatform;

import java.util.ArrayList;
import java.util.List;

public class EasyConfig {
    public static final List<String> DEFAULT_CONTAINERS = List.of(
        "minecraft:chest", "minecraft:trapped_chest", "minecraft:barrel", "#minecraft:shulker_boxes",
        "#c:chests", "#c:barrels", "#forge:chests", "#forge:barrels");
    // ender chests share contents everywhere, the rest are machines with 9 slots
    public static final List<String> DEFAULT_IGNORED = List.of(
        "minecraft:ender_chest", "minecraft:crafter", "minecraft:dispenser", "minecraft:dropper", "#c:chests/ender", "#forge:chests/ender");

    public static ConfigClassHandler<EasyConfig> HANDLER = ConfigClassHandler.createBuilder(EasyConfig.class)
        .serializer(config -> GsonConfigSerializerBuilder.create(config)
            .setPath(YACLPlatform.getConfigDir().resolve("easyfind.json"))
            .build())
        .build();

    // Cosmetics
    @SerialEntry(comment = "Darkened Background")
    public static boolean darkenBG = true;
    @SerialEntry
    public static boolean showDescription = true;
    @SerialEntry
    public static boolean coloredRarity = true;
    @SerialEntry
    public static ItemCount itemCount = ItemCount.RIGHT;

    // Behaviour
    @SerialEntry
    public static ReplaceNeighbor replaceNeighbor = ReplaceNeighbor.CURRENT;
    @SerialEntry
    public static KeepScreen keepScreenOn = KeepScreen.SHIFT;
    @SerialEntry
    public static boolean forcedReplace = false;
    @SerialEntry
    public static boolean ignoreExisting = false;
    @SerialEntry
    public static boolean saveHistory = true;
    @SerialEntry
    public static boolean showDisabledItem = false;

    // Containers (#3): block id, #tag or namespace:*
    @SerialEntry
    public static boolean autoDetectContainers = true;
    @SerialEntry
    public static List<String> containerBlocks = new ArrayList<>(DEFAULT_CONTAINERS);
    @SerialEntry
    public static List<String> ignoredBlocks = new ArrayList<>(DEFAULT_IGNORED);

    public enum ReplaceNeighbor {CURRENT, NEXT, PREVIOUS}
    public enum KeepScreen {SHIFT, ALWAYS}
    public enum ItemCount {RIGHT, ICON, OFF}
}
