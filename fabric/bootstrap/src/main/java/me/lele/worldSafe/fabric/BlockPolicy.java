package me.lele.worldSafe.fabric;

import me.lele.worldSafe.core.MobBlockChanges;

/** Native callbacks establish short, exception-safe contexts around vanilla work. */
public final class BlockPolicy {
    private static final ThreadLocal<Object> ACTOR = new ThreadLocal<Object>();
    private static final ThreadLocal<String> REASON = new ThreadLocal<String>();

    private BlockPolicy() { }

    public static Object pushActor(Object actor) {
        Object previous = ACTOR.get();
        ACTOR.set(actor);
        return previous;
    }

    public static void restoreActor(Object previous) {
        if (previous == null) { ACTOR.remove(); } else { ACTOR.set(previous); }
    }

    public static String pushReason(String reason) {
        String previous = REASON.get();
        REASON.set(reason);
        return previous;
    }

    public static void restoreReason(String previous) {
        if (previous == null) { REASON.remove(); } else { REASON.set(previous); }
    }

    public static Object entityWorld(Object actor) {
        return actor instanceof NativeEntityAccess ? ((NativeEntityAccess) actor).worldsafe$getWorld() : null;
    }

    /** Cancel the whole burn operation: vanilla can prime TNT even when its block write fails. */
    public static boolean cancelFireBurn(Object world) {
        return FabricServices.enabled("fireSpreadPrevention", world);
    }

    public static boolean blockChange(Object world, Object position, Object nextState, Object explicitActor) {
        Object actor = explicitActor == null ? ACTOR.get() : explicitActor;
        if (actor == null && REASON.get() == null) { return false; }
        if (FabricServices.policy(world) == null) { return false; }
        NativeAccess access = FabricServices.nativeAccess();
        String before = access.blockType(world, position);
        String after = access.stateType(nextState);
        String type = access.entityType(actor);
        boolean air = "minecraft:air".equals(after) || "minecraft:cave_air".equals(after)
                || "minecraft:void_air".equals(after);
        if ("minecraft:decorated_pot".equals(before)
                && FabricServices.enabled("decoratedPotProjectileProtection", world)
                && access.isProjectile(actor)) { return true; }
        if ("minecraft:farmland".equals(before) && ("minecraft:dirt".equals(after)
                || "minecraft:grass_block".equals(after)) && actor != null
                && FabricServices.enabled("cropTrampleProtection", world)) { return true; }
        if ("minecraft:sulfur_cube".equals(type) && "minecraft:water".equals(before)
                && "minecraft:frosted_ice".equals(after)
                && FabricServices.enabled("sulfurCubeWaterFreezingPrevention", world)) { return true; }
        String feature = mobFeature(type);
        if (feature != null && before.startsWith("minecraft:") && after.startsWith("minecraft:")
                && MobBlockChanges.matches(type.substring(10), before.substring(10), after.substring(10))
                && FabricServices.enabled(feature, world)) { return true; }
        feature = null;
        if ("minecraft:ender_dragon".equals(type) && "dragon".equals(REASON.get()) && air) { feature = "enderDragonBlockDestructionProtection"; }
        else if (("minecraft:wither".equals(type) || "minecraft:wither_skull".equals(type)) && air) {
            feature = "witherExplosionProtection";
        }
        if (feature != null && FabricServices.enabled(feature, world)) { return true; }
        if (air && before.endsWith("_door") && "break_door".equals(REASON.get())
                && FabricServices.enabled("mobDoorBreakProtection", world)) { return true; }
        if ("minecraft:snow_golem".equals(type) && "minecraft:snow".equals(after)
                && FabricServices.enabled("snowGolemSnowTrailPrevention", world)) { return true; }
        boolean fire = "minecraft:fire".equals(after) || "minecraft:soul_fire".equals(after);
        String reason = REASON.get();
        if (FabricServices.enabled("fireSpreadPrevention", world)) {
            if (("fire".equals(reason) || "lava".equals(reason)) && fire && !before.equals(after)) { return true; }
            if ("fire".equals(reason) && air && !"minecraft:fire".equals(before)
                    && !"minecraft:soul_fire".equals(before) && !"minecraft:air".equals(before)) { return true; }
        }
        if (fire && !before.equals(after) && FabricServices.enabled("fireIgnitionPrevention", world)
                && ("minecraft:lightning_bolt".equals(type) || "minecraft:fireball".equals(type)
                    || "minecraft:small_fireball".equals(type) || "minecraft:end_crystal".equals(type)
                    || "minecraft:arrow".equals(type) || "minecraft:spectral_arrow".equals(type))) { return true; }
        return ExplosionPolicy.protectWindChargeBlock(world, actor, position);
    }

    private static String mobFeature(String type) {
        switch (type) {
            case "minecraft:enderman": return "enderManBlockPickupProtection";
            case "minecraft:silverfish": return "silverfishBlockChangeProtection";
            case "minecraft:rabbit": return "rabbitCropEatingProtection";
            case "minecraft:sheep": return "sheepGrassEatingProtection";
            case "minecraft:villager": return "villagerCropModificationProtection";
            case "minecraft:ravager": return "ravagerBlockDestructionProtection";
            case "minecraft:fox": return "foxBerryHarvestProtection";
            default: return null;
        }
    }

    public static boolean cancelProjectileBlock(Object world, Object projectile, boolean decoratedPot, boolean campfire) {
        if (decoratedPot && FabricServices.enabled("decoratedPotProjectileProtection", world)) { return true; }
        if (campfire && FabricServices.enabled("fireIgnitionPrevention", world)) { return true; }
        String type = FabricServices.nativeAccess().entityType(projectile);
        if ("minecraft:breeze_wind_charge".equals(type)
                && FabricServices.enabled("breezeWindChargeImpactCancel", world)) { return true; }
        return !campfire && ("minecraft:wind_charge".equals(type) || "minecraft:breeze_wind_charge".equals(type))
                && FabricServices.enabled("windChargeBlockDestructionProtection", world);
    }
}
