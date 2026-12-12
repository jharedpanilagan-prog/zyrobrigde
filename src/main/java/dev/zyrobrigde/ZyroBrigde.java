package dev.zyrobrigde;

import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.Chest;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public final class ZyroBrigde extends JavaPlugin implements Listener {
    private static final Pattern HEX_LEGACY = Pattern.compile("(?i)§x(§[0-9a-f]){6}");
    private static final Pattern HEX_AMPERSAND = Pattern.compile("(?i)&#[0-9a-f]{6}");

    private Plugin donutSell;
    private Method getSellManager;
    private Method getSaleValue;
    private Method economyHook;
    private Method getVaultEconomy;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        donutSell = getServer().getPluginManager().getPlugin("DonutSell");
        if (donutSell == null || !donutSell.isEnabled()) {
            getLogger().severe("DonutSell is missing or disabled; zyrobrigde will not enable.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        try {
            getSellManager = donutSell.getClass().getMethod("getSellManager");
            Object manager = getSellManager.invoke(donutSell);
            getSaleValue = manager.getClass().getMethod("getSaleValue", ItemStack.class, Player.class);

            Class<?> economyClass = Class.forName(
                    "xyz.sirsnaryo.donutsell.managers.EconomyManager", true, donutSell.getClass().getClassLoader());
            economyHook = economyClass.getMethod("hook");
            getVaultEconomy = economyClass.getMethod("getVaultEconomy");
        } catch (ReflectiveOperationException ex) {
            getLogger().severe("Could not connect to the DonutSell 1.6 API: " + ex.getMessage());
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        getServer().getPluginManager().registerEvents(this, this);
        getLogger().info("Connected to DonutSell. Special Sell Axe chest selling is ready.");
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onChestUse(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getClickedBlock() == null) return;
        Player player = event.getPlayer();
        ItemStack held = event.getItem();
        if (!isSpecialSellAxe(held)) return;
        Block clicked = event.getClickedBlock();
        if (!(clicked.getState() instanceof Chest chest)) return;

        event.setCancelled(true);
        if (!player.hasPermission("zyrobrigde.use")) {
            send(player, "messages.no-permission");
            return;
        }

        Inventory inventory = chest.getInventory(); // Includes both halves of a double chest.
        List<Integer> slotsToSell = new ArrayList<>();
        double total = 0.0;
        try {
            Object manager = getSellManager.invoke(donutSell);
            for (int slot = 0; slot < inventory.getSize(); slot++) {
                ItemStack stack = inventory.getItem(slot);
                if (stack == null || stack.getType().isAir()) continue;
                double value = ((Number) getSaleValue.invoke(manager, stack.clone(), player)).doubleValue();
                if (Double.isFinite(value) && value > 0.0) {
                    slotsToSell.add(slot);
                    total += value;
                }
            }
        } catch (ReflectiveOperationException | RuntimeException ex) {
            getLogger().warning("Could not calculate chest sale for " + player.getName() + ": " + ex.getMessage());
            send(player, "messages.error");
            return;
        }

        if (slotsToSell.isEmpty() || !Double.isFinite(total) || total <= 0.0) {
            send(player, "messages.no-items");
            return;
        }

        // Fail closed: only proceed when DonutSell confirms its Vault hook is active.
        // A successful Vault transaction is required before any chest slot is cleared.
        try {
            String hook = String.valueOf(economyHook.invoke(null));
            Object economy = getVaultEconomy.invoke(null);
            if (!"vault".equalsIgnoreCase(hook) || economy == null) {
                send(player, "messages.no-economy");
                return;
            }
            Method deposit = economy.getClass().getMethod("depositPlayer", org.bukkit.OfflinePlayer.class, double.class);
            Object response = deposit.invoke(economy, player, total);
            Method success = response.getClass().getMethod("transactionSuccess");
            if (!Boolean.TRUE.equals(success.invoke(response))) {
                send(player, "messages.error");
                return;
            }
        } catch (ReflectiveOperationException | RuntimeException ex) {
            getLogger().warning("Vault payout failed for " + player.getName() + ": " + ex.getMessage());
            send(player, "messages.error");
            return;
        }

        // The payout succeeded; remove only the exact slots priced as sellable.
        for (int slot : slotsToSell) inventory.setItem(slot, null);
        player.updateInventory();
        String message = getConfig().getString("messages.sold", "&aSold %items% item stack(s) for $%money%.")
                .replace("%items%", Integer.toString(slotsToSell.size()))
                .replace("%money%", String.format(Locale.US, "%.2f", total));
        player.sendMessage(color(message));
    }

    private boolean isSpecialSellAxe(ItemStack item) {
        if (item == null || item.getType() != Material.DIAMOND_AXE || !item.hasItemMeta()) return false;
        ItemMeta meta = item.getItemMeta();
        if (meta == null || !meta.hasDisplayName()) return false;
        String name = normalize(meta.getDisplayName());
        return "SPECIAL SELL AXE".equals(name);
    }

    private String normalize(String input) {
        String text = HEX_LEGACY.matcher(input).replaceAll("");
        text = HEX_AMPERSAND.matcher(text).replaceAll("");
        text = ChatColor.stripColor(text);
        return text == null ? "" : text.trim().toUpperCase(Locale.ROOT);
    }

    private void send(Player player, String path) {
        player.sendMessage(color(getConfig().getString(path, "&cAn error occurred.")));
    }

    private String color(String message) {
        return ChatColor.translateAlternateColorCodes('&', message == null ? "" : message);
    }
}
