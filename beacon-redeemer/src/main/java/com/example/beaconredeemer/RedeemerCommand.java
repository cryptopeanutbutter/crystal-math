package com.example.beaconredeemer;

import dev.lixqa.amethystControl.MintLedger;
import dev.lixqa.amethystControl.util.MintedCrystalUtil;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Level;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.plugin.java.JavaPlugin;

public final class RedeemerCommand implements CommandExecutor {

    private final BeaconRedeemerPlugin plugin;
    private final MintLedger ledger;
    private final NamespacedKey mintedCrystalKey;
    private final BeaconProximityChecker beaconChecker;
    private final CryptoPayoutService payoutService;
    private final Set<UUID> pendingRedemptions;

    public RedeemerCommand(BeaconRedeemerPlugin plugin,
                           MintLedger ledger,
                           NamespacedKey mintedCrystalKey,
                           BeaconProximityChecker beaconChecker,
                           CryptoPayoutService payoutService,
                           Set<UUID> pendingRedemptions) {
        this.plugin = plugin;
        this.ledger = ledger;
        this.mintedCrystalKey = mintedCrystalKey;
        this.beaconChecker = beaconChecker;
        this.payoutService = payoutService;
        this.pendingRedemptions = pendingRedemptions;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ChatColor.RED + "Only players can redeem minted crystals.");
            return true;
        }

        if (!player.hasPermission("beaconredeemer.redeem")) {
            player.sendMessage(ChatColor.RED + "You do not have permission to use this command.");
            return true;
        }

        if (!beaconChecker.isNearBeacon(player.getLocation())) {
            player.sendMessage(ChatColor.RED + "You must stand within " + beaconChecker.getRadius() + " blocks of a beacon to redeem a crystal.");
            return true;
        }

        ItemStack heldItem = player.getInventory().getItemInMainHand();
        if (heldItem == null || heldItem.getType() != Material.AMETHYST_SHARD) {
            player.sendMessage(ChatColor.RED + "Hold a minted amethyst crystal in your main hand.");
            return true;
        }

        Optional<UUID> ledgerIdOpt = MintedCrystalUtil.readLedgerId(heldItem, mintedCrystalKey);
        if (ledgerIdOpt.isEmpty()) {
            player.sendMessage(ChatColor.RED + "The crystal in your hand is not registered in the ledger.");
            return true;
        }

        UUID ledgerId = ledgerIdOpt.get();
        if (!pendingRedemptions.add(ledgerId)) {
            player.sendMessage(ChatColor.YELLOW + "This crystal is already being processed.");
            return true;
        }

        player.sendMessage(ChatColor.GOLD + "Redeeming your crystal. Please wait...");

        UUID playerId = player.getUniqueId();
        String playerName = player.getName();
        double payoutAmount = plugin.getConfig().getDouble("wallet.payout-amount", 0.0d);
        JavaPlugin javaPlugin = plugin;

        Bukkit.getScheduler().runTaskAsynchronously(javaPlugin, () -> {
            try {
                boolean updated = ledger.markRedeemed(ledgerId);
                if (!updated) {
                    Bukkit.getScheduler().runTask(javaPlugin, () -> {
                        Player target = Bukkit.getPlayer(playerId);
                        if (target != null) {
                            target.sendMessage(ChatColor.RED + "That crystal has already been redeemed.");
                        }
                    });
                    pendingRedemptions.remove(ledgerId);
                    return;
                }

                Bukkit.getScheduler().runTask(javaPlugin, () -> consumeCrystalFromInventory(playerId, ledgerId));

                CompletableFuture<PayoutResult> payoutFuture;
                try {
                    payoutFuture = payoutService.sendPayout(ledgerId, playerId, playerName);
                } catch (Exception ex) {
                    plugin.getPluginLogger().log(Level.SEVERE, "Failed to dispatch payout request", ex);
                    Bukkit.getScheduler().runTask(javaPlugin, () -> notifyPayoutFailure(playerId));
                    pendingRedemptions.remove(ledgerId);
                    return;
                }

                payoutFuture.whenComplete((result, error) -> Bukkit.getScheduler().runTask(javaPlugin, () -> {
                    try {
                        Player target = Bukkit.getPlayer(playerId);
                        if (error != null) {
                            plugin.getPluginLogger().log(Level.SEVERE, "Error delivering payout for ledger " + ledgerId, error);
                            if (target != null) {
                                notifyPayoutFailure(target);
                            }
                        } else if (!result.success()) {
                            plugin.getPluginLogger().warning("Wallet service rejected payout for ledger " + ledgerId + " with status " + result.statusCode());
                            if (target != null) {
                                notifyPayoutFailure(target);
                            }
                        } else if (target != null) {
                            String amountText = payoutAmount > 0.0d ? ChatColor.GREEN + String.format(Locale.ROOT, "%.8f", payoutAmount) + ChatColor.GOLD + " " + plugin.getConfig().getString("wallet.asset-symbol", "tokens") : "";
                            if (!amountText.isEmpty()) {
                                target.sendMessage(ChatColor.GREEN + "Success! " + ChatColor.GOLD + "Your payout of " + amountText + " has been submitted.");
                            } else {
                                target.sendMessage(ChatColor.GREEN + "Success! Your payout request has been submitted.");
                            }
                        }
                    } finally {
                        pendingRedemptions.remove(ledgerId);
                    }
                }));
            } catch (MintLedger.LedgerException ex) {
                plugin.getPluginLogger().log(Level.SEVERE, "Failed to update ledger for crystal " + ledgerId, ex);
                Bukkit.getScheduler().runTask(javaPlugin, () -> {
                    Player target = Bukkit.getPlayer(playerId);
                    if (target != null) {
                        target.sendMessage(ChatColor.RED + "An internal error occurred while redeeming your crystal.");
                    }
                });
                pendingRedemptions.remove(ledgerId);
            }
        });
        return true;
    }

    private void notifyPayoutFailure(UUID playerId) {
        Player target = Bukkit.getPlayer(playerId);
        if (target != null) {
            notifyPayoutFailure(target);
        }
    }

    private void notifyPayoutFailure(Player player) {
        player.sendMessage(ChatColor.RED + "Your crystal was redeemed but the payout failed. Please contact an administrator.");
    }

    private void consumeCrystalFromInventory(UUID playerId, UUID ledgerId) {
        Player player = Bukkit.getPlayer(playerId);
        if (player == null) {
            return;
        }
        PlayerInventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack == null || stack.getType() != Material.AMETHYST_SHARD) {
                continue;
            }
            Optional<UUID> uuid = MintedCrystalUtil.readLedgerId(stack, mintedCrystalKey);
            if (uuid.isPresent() && uuid.get().equals(ledgerId)) {
                int amount = stack.getAmount();
                if (amount <= 1) {
                    inventory.setItem(slot, null);
                } else {
                    stack.setAmount(amount - 1);
                    inventory.setItem(slot, stack);
                }
                player.updateInventory();
                return;
            }
        }
    }
}
