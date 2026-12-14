package me.lele.worldSafe.core;

/** Vanilla registry paths. Platform adapters handle legacy names and namespaces. */
public final class MobBlockChanges {
    private MobBlockChanges() { }

    public static boolean matches(String actor, String before, String after) {
        switch (actor) {
            case "enderman":
                return empty(before) != empty(after);
            case "silverfish":
                // Legacy Bukkit groups every infested block under one material.
                if ("infested".equals(after)) {
                    return "stone".equals(before) || "cobblestone".equals(before) || "stone_bricks".equals(before);
                }
                return (("infested".equals(before) || before.startsWith("infested_")) && empty(after))
                        || (after.startsWith("infested_") && before.equals(after.substring("infested_".length())));
            case "rabbit":
                return "carrots".equals(before) && (empty(after) || before.equals(after));
            case "sheep":
                return ("grass_block".equals(before) && "dirt".equals(after))
                        || (("short_grass".equals(before) || "grass".equals(before)) && empty(after));
            case "villager":
                return (crop(before) && empty(after)) || (empty(before) && crop(after));
            case "ravager":
                return (before.endsWith("_leaves") || crop(before)) && empty(after);
            case "fox":
                return before.equals(after) && ("sweet_berry_bush".equals(before)
                        || "cave_vines".equals(before) || "cave_vines_plant".equals(before));
            default:
                return false;
        }
    }

    private static boolean empty(String block) {
        return "air".equals(block) || "cave_air".equals(block) || "void_air".equals(block)
                || "water".equals(block);
    }

    private static boolean crop(String block) {
        return "wheat".equals(block) || "carrots".equals(block) || "potatoes".equals(block)
                || "beetroots".equals(block) || "torchflower_crop".equals(block) || "pitcher_crop".equals(block);
    }
}
