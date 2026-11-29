# Melonite SMP

A semi-vanilla survival PvP SMP core for Paper 26.3.

## Plugin features in v1.1.0

- Persistent UUID-based player balances and configurable starting money
- /balance, /bal and /money
- /pay player amount
- /bounty player amount and /bounty top
- PvP kill/death tracking, K/D and configurable kill rewards
- Bounty payout to the player who eliminates the target
- /stats [player]
- /sethome and /home
- /setspawn and /spawn
- Admin-created public warps: /setwarp, /warp and /warps
- In-game market GUI: /shop (iron, golden apples, ender pearls and diamonds)
- YAML persistence, configuration and admin reload

## Build

Requires Java 25 and Maven. Run:

```bash
mvn -B clean package
```

The JAR is `target/MeloniteSMP-1.1.0.jar`. GitHub Actions builds it automatically on pushes to main; download the `MeloniteSMP-plugin` artifact from the latest successful run in the Actions tab.

## Install on Falix

1. Confirm the Falix server is actually running Paper 26.3 and Java 25.
2. Stop the server and back up your world and plugins folder.
3. Upload only `MeloniteSMP-1.1.0.jar` into `plugins/`.
4. Start once to generate the plugin data folder, then check the console.
5. Test commands on a staging world before opening the server.

## Planned / separate systems

This plugin is an initial integrated core, not a finished DonutSMP-scale network. The following planned features are not included in this JAR yet: auction house, player-owned shops, player trading GUI, crates, custom loot tables, supply drops, KOTH, treasure hunts, dungeons, combat tagging and combat-log punishment, player warps with ownership, Discord integration, voting, anti-cheat, rollback, staff dashboard and a full custom spawn world. Some are better handled by established server plugins.

Recommended separate plugins to evaluate for your exact Paper build: LuckPerms, Vault, EssentialsX, CoreProtect, WorldGuard, GrimAC, DiscordSRV, TAB, AuctionHouse, PlayerWarps, BetterRTP and a voting plugin. Check compatibility before installing; avoid duplicate economy or teleport systems.

## Map

A playable world map is a separate Minecraft world folder or schematic, not something produced by this plugin JAR. Decide whether you want a custom playable spawn world (plaza, market, crates, PvP arena, portals) or a live browser map such as BlueMap. The world format and installation steps differ.

## Important compatibility note

The Maven build currently targets the Paper API artifact `26.3-R0.1-SNAPSHOT` and Java 25. PaperSpigot is commonly referred to as Paper; confirm the exact Falix software/version and check the GitHub Actions build result before installing. Never overwrite your live world without a backup.
