# zyrobrigde

A small Paper plugin that connects the **SKCrates Special Sell Axe** to **DonutSell 1.6**.

## What it does

- Right-click a chest while holding the SKCrates item named **SPECIAL SELL AXE**.
- Uses DonutSell's `SellManager#getSaleValue(ItemStack, Player)` for sale values.
- Supports single and double chests.
- Leaves items with a zero sale value in the chest.
- Deposits the payout through the Vault economy hook.
- Removes sellable chest stacks only after Vault confirms the deposit succeeded.

## Requirements

- Paper 26.3
- Java 25
- DonutSell 1.6
- SKCrates 1.0.18
- Vault-compatible economy provider; the bridge currently requires DonutSell's active economy hook to be `vault`.

The plugin fails closed when the Vault hook is unavailable. The DonutSell integration still needs verification against the exact installed DonutSell JAR before production use.

## Install

1. Build with `gradle build`.
2. Copy `build/libs/zyrobrigde-1.0.1.jar` into the server's `plugins` folder.
3. Ensure DonutSell, SKCrates, Vault, and a Vault economy provider are installed and enabled.
4. Restart the server.

Permission: `zyrobrigde.use` (default: true).
Messages are configurable in `plugins/zyrobrigde/config.yml`.

This plugin does not modify either dependency JAR.
