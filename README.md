# zyrobrigde

A small Paper plugin that connects the **SKCrates Special Sell Axe** to **DonutSell 1.6**.

## What it does

- Right-click a chest while holding the SKCrates item named **SPECIAL SELL AXE**.
- Uses DonutSell's own `SellManager#getSaleValue(ItemStack, Player)` for prices, player multipliers, blacklist rules, and supported shulker-box valuation.
- Supports single and double chests.
- Leaves items with a zero sale value in the chest.
- Deposits the payout through DonutSell's active Vault economy hook.
- Removes sellable chest stacks only after Vault confirms the deposit succeeded.

## Requirements

- Paper (or a compatible Bukkit server) 1.21+
- Java 21+
- DonutSell 1.6
- SKCrates 1.0.18 (provides the Special Sell Axe)
- Vault-compatible economy provider, with DonutSell reporting its active economy hook as `vault`

The plugin intentionally fails closed when DonutSell is not using its Vault hook. DonutSell's non-Vault payout method returns no success result, so using it would not allow this bridge to guarantee that chest items are never removed after a failed payout.

## Install

1. Build with `gradle build`.
2. Copy `build/libs/zyrobrigde-1.0.0.jar` into the server's `plugins` folder.
3. Ensure DonutSell, SKCrates, Vault, and a Vault economy provider are installed and enabled.
4. Restart the server.

Permission: `zyrobrigde.use` (default: true).
Messages are configurable in `plugins/zyrobrigde/config.yml`.

## Notes

This plugin does not modify either dependency JAR. It uses reflection for DonutSell's public methods so the DonutSell JAR is not bundled into the bridge.
