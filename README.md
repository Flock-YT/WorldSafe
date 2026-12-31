**English** | [中文](README_CN.md)

# WorldSafe

<img src="assets/branding/worldsafe-logo.png" alt="WorldSafe logo" width="160" height="160">

WorldSafe lets you configure protections per world or dimension. By default, creeper and TNT explosions still deal damage but leave blocks intact.

[Download WorldSafe](https://github.com/Flock-YT/WorldSafe/releases) · [Bukkit plugin](#bukkit-plugin) · [Fabric mod](#fabric-mod) · [Feature availability table](#feature-availability-table)

## Bukkit plugin

For Bukkit, Spigot, and Paper servers running Minecraft **1.8.8–26.4.1**.

1. Place `WorldSafe-bukkit-<version>.jar` in the server's `plugins` directory and restart the server.
2. Edit `plugins/WorldSafe/config.yml` using your **world names**. The defaults are `world`, `world_nether`, and `world_the_end`.
3. Save and run `/worldsafe reload`. Commands require `worldsafe.admin`, granted to operators by default.

Add the following to protect farmland from trampling in both `world` and `survival`.

```yaml
cropTrampleProtection:
  - world
  - survival
```

## Fabric mod

Supports [listed Minecraft releases](fabric/versions.lock.json) from **1.14 to 26.4.1**. Requires **Fabric Loader 0.19.5 or newer**. Fabric API is optional.

<details>
<summary>Check which Java version you need</summary>

| Minecraft | Minimum Java |
| --- | --- |
| 1.14–1.16.5 | 8 |
| 1.17–1.17.1 | 16 |
| 1.18–1.20.4 | 17 |
| 1.20.5–1.21.11 | 21 |
| 26.1–26.4.1 | 25 |

</details>

1. Place `WorldSafe-fabric-<version>.jar` in the server's `mods` directory and restart the server. For singleplayer or LAN, the host installs the mod in the local game's `mods` directory. Joining players don't need it.
2. Start the server or open a singleplayer world, then edit `config/worldsafe/config.yml` using **dimension IDs**. The defaults cover the Overworld, Nether, and End.
3. Save and run `/worldsafe reload`. The console, operators at level 2 or higher, and the singleplayer owner can use the commands.

Add the following to protect farmland from trampling in the Overworld.

```yaml
cropTrampleProtection:
  - minecraft:overworld
```

| Dimension | Dimension ID | Accepted alias |
| --- | --- | --- |
| Overworld | `minecraft:overworld` | `world` |
| Nether | `minecraft:the_nether` | `world_nether` |
| End | `minecraft:the_end` | `world_the_end` |

Use the full ID for custom dimensions, such as `example:moon`.

<a id="feature-availability"></a>

## Feature availability table

Add the settings you need to `config.yml`. Each protection applies only to the worlds or dimensions listed under it. Omitted features are off. Each group shows the minimum Minecraft version. WorldSafe skips unsupported features.

<details>
<summary>Commands, global settings, and statistics</summary>

- Use `/worldsafe help` for command help and `/worldsafe reload` to apply changes. Failed reloads keep the previous settings.
- Set `enabled: false` to disable all protections.
- Bukkit enables bStats by default. Set `enabled-bstats: false` to opt out. Fabric sends no statistics.
- An invalid configuration at startup disables the Bukkit plugin or prevents the Fabric server or singleplayer world from loading.

</details>

<details open>
<summary><strong>Minecraft 1.8.8+ · Explosions, fire, farmland, and mobs</strong></summary>

### Stop explosions entirely

- **`bedExplosionCancel`** - Stop regular beds from exploding. On Bukkit, leave the Overworld out of this list. Fabric follows vanilla bed rules for each dimension. Straw beds never explode.
- **`tntExplosionCancel`** - Fully prevent TNT and TNT minecart explosions.
- **`creeperExplosionCancel`** - Fully prevent creeper explosions.
- **`endCrystalExplosionCancel`** - Fully prevent end crystal explosions.
- **`ghastExplosionCancel`** - Prevent ghast fireball explosions and cancel fireball damage.
- **`witherExplosionCancel`** - Fully prevent wither and wither skull explosions.

### Protect blocks and decorations while keeping explosion damage

- **`bedExplosionProtection`** - Protect blocks around standard bed explosions while retaining explosion damage. Straw beds are not included because they do not explode.
- **`tntExplosionProtection`** - Prevent TNT and TNT minecart explosions from destroying blocks.
- **`creeperExplosionProtection`** - Protect against block and decoration damage from creeper explosions.
- **`endCrystalExplosionPrevention`** - Prevent end crystal explosions from destroying blocks.
- **`ghastExplosionProtection`** - Prevent ghast fireballs from destroying blocks while keeping damage.
- **`witherExplosionProtection`** - Prevent withers and wither skulls from destroying blocks.

### Other protections

- **`cropTrampleProtection`** - Prevent farmland from being trampled into dirt.
- **`dragonEggTeleportationPrevention`** - Prevent dragon eggs from teleporting when touched.
- **`fireSpreadPrevention`** - Stop fire from spreading and burning nearby blocks. On Fabric, this also keeps spreading fire from igniting TNT. Fire can still go out naturally.
- **`fireIgnitionPrevention`** - Prevent fireballs, lightning, explosions, end crystals, and burning arrows from igniting blocks.
- **`enderDragonBlockDestructionProtection`** - Prevent the Ender Dragon from destroying blocks.
- **`enderManBlockPickupProtection`** - Prevent endermen from picking up or moving blocks.
- **`silverfishBlockChangeProtection`** - Prevent silverfish from entering or breaking infested blocks.
- **`rabbitCropEatingProtection`** - Prevent rabbits from eating crops.
- **`sheepGrassEatingProtection`** - Prevent sheep from eating grass.
- **`villagerCropModificationProtection`** - Prevent villagers from harvesting or planting crops.
- **`mobDoorBreakProtection`** - Prevent mobs from breaking doors.
- **`snowGolemSnowTrailPrevention`** - Prevent snow golems from leaving snow trails.

</details>

<details>
<summary><strong>Minecraft 1.13+ · Turtle eggs and phantoms</strong></summary>

- **`turtleEggTrampleProtection`** - Prevent players and mobs from trampling turtle eggs.
- **`phantomDamagePrevention`** - Prevent phantoms from damaging players or other entities.

</details>

<details>
<summary><strong>Minecraft 1.14+ · Ravagers, foxes, and wither roses</strong></summary>

- **`ravagerBlockDestructionProtection`** - Prevent ravagers from destroying blocks.
- **`foxBerryHarvestProtection`** - Prevent foxes from harvesting sweet berries and glow berries.
- **`witherRoseFormationPrevention`** - Prevent wither roses from forming.

</details>

<details>
<summary><strong>Minecraft 1.16+ · Respawn anchors</strong></summary>

### Stop explosions entirely

- **`respawnAnchorExplosionCancel`** - Prevent charged respawn anchors from exploding outside the Nether.

### Protect blocks and decorations while keeping explosion damage

- **`respawnAnchorExplosionPrevention`** - Prevent respawn anchor explosions from destroying blocks while keeping explosion damage.

</details>

<details>
<summary><strong>Minecraft 1.20.3+ · Decorated pots</strong></summary>

- **`decoratedPotProjectileProtection`** - Prevent projectiles from breaking decorated pots.

</details>

<details>
<summary><strong>Minecraft 1.21+ · Wind charges and weaving</strong></summary>

- **`windChargeBlockDestructionProtection`** - Prevent wind charges from players and breezes from breaking fragile blocks such as decorated pots and chorus flowers. Damage and knockback still apply.
- **`breezeWindChargeImpactCancel`** - Cancel impacts from breeze wind charges without affecting those fired by players. Damage or knockback may still occur on Bukkit or Spigot servers without Paper.
- **`weavingCobwebFormationPrevention`** - Prevent the weaving effect from creating cobwebs.

</details>

<details>
<summary><strong>Minecraft 26.2+ · Sulfur cubes</strong></summary>

### Stop explosions entirely

- **`sulfurCubeExplosionCancel`** - Stop sulfur cubes from exploding after consuming TNT. Damage or knockback may still occur on Bukkit or Spigot servers without Paper.

### Protect blocks and decorations while keeping explosion damage

- **`sulfurCubeExplosionProtection`** - Prevent sulfur cube explosions from destroying blocks while keeping explosion damage.

</details>

<details>
<summary><strong>Minecraft 26.4+ · Brittle ice and sulfur cubes</strong></summary>

- **`brittleIceTrampleProtection`** - Prevent players and mobs from cracking brittle ice by stepping on it.
- **`sulfurCubeWaterFreezingPrevention`** - Prevent cold sulfur cubes from turning water into frosted ice.

</details>

## Project information

<details>
<summary>Compatibility testing</summary>

The Bukkit plugin and shared core target Java 8 bytecode. The plugin builds against the Spigot 1.8.8 API. Use the Java version required by your server.

[Fabric CI](.github/workflows/fabric-compatibility.yml) checks compilation and native hooks offline for each supported release. In-game test coverage varies by release.

</details>

This bStats chart counts Bukkit installations only.

![WorldSafe Plugin Installation Chart](https://bstats.org/signatures/bukkit/WorldSafe.svg)

[Building and contributing](CONTRIBUTING.md)

WorldSafe is licensed under the [MIT License](LICENSE).

[CalVer release guide](docs/RELEASING.md)
