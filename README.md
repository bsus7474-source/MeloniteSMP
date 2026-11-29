# Melonite SMP

A semi-vanilla survival PvP SMP foundation for Paper. The goal is player freedom: build hidden bases, mine, trade, fight, hunt bounties and grow an economy.

## Included in this repository

### MeloniteSMP Paper plugin (Java 21 / Paper 1.21.4 API)
- Persistent player balances stored by UUID in `plugins/MeloniteSMP/players.yml`
- Starting balance ($250) and configurable kill rewards
- Player-to-player payments: `/pay <player> <amount>`
- Balance lookup: `/balance`, `/bal`, `/money`
- Player bounty placement: `/bounty <player> <amount>`
- Top active bounty listing: `/bounty top`
- Bounty payout to the player who eliminates the target
- PvP kill/death tracking and K/D stats: `/stats [player]`
- Admin reload command: `/melonite reload`
- Basic permission nodes: `melonite.admin`, `melonite.bounty`, `melonite.economy`

### Server design checklist
The following are planned server systems and configuration/integration targets, not all implemented by this core plugin yet:
- Survival world, Nether and End; wilderness PvP; protected spawn
- Player shops, auction house, trading and player warps
- Supply drops, KOTH, treasure hunts, events and leaderboards
- Custom loot, crates, cosmetics and seasonal rewards
- Combat tagging/logging protection, anti-cheat and grief rollback
- Discord integration, voting, ranks and moderation tools

Recommended Paper plugins to add separately after checking compatibility with your exact server version: LuckPerms, Vault, EssentialsX, CoreProtect, WorldGuard, GrimAC, DiscordSRV, TAB, AuctionHouse, PlayerWarps, BetterRTP and a voting plugin. Avoid installing multiple plugins that duplicate the same feature.

## Build

Requires Java 21 and Maven:

```bash
mvn clean package
```

The plugin JAR is written to `target/MeloniteSMP-1.0.0.jar`.

GitHub Actions also builds the JAR on pushes to `main`. Open the repository's **Actions** tab, open the latest successful **Build Melonite SMP** run, and download the `MeloniteSMP-plugin` artifact.

## Install on Falix

1. Stop the server.
2. Upload `MeloniteSMP-1.0.0.jar` into `plugins/` using the Falix file manager.
3. Start the server once to generate the plugin config and data folder.
4. Stop the server before editing `plugins/MeloniteSMP/config.yml`.
5. Restart and check the console for `Melonite SMP core enabled.`

Do not upload the source folder or ZIP as the plugin. The server needs the compiled `.jar` file in its `plugins` directory.

## Important

This is the initial core foundation, not a finished DonutSMP-scale network. Test on a separate world before production. Back up the world and plugin data before updates. The current build targets Paper 1.21.4 and Java 21; confirm your Falix server version matches before installing.
