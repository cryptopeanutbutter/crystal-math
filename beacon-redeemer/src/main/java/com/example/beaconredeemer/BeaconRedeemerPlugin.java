package com.example.beaconredeemer;

import dev.lixqa.amethystControl.AmethystControl;
import dev.lixqa.amethystControl.MintLedger;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;
import org.bukkit.NamespacedKey;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

public final class BeaconRedeemerPlugin extends JavaPlugin {

    private MintLedger ledger;
    private NamespacedKey mintedCrystalKey;
    private CryptoPayoutService payoutService;
    private BeaconProximityChecker beaconChecker;
    private final Set<UUID> pendingRedemptions = ConcurrentHashMap.newKeySet();

    @Override
    public void onEnable() {
        saveDefaultConfig();

        Plugin other = getServer().getPluginManager().getPlugin("AmethystControl");
        if (!(other instanceof AmethystControl control)) {
            getLogger().severe("AmethystControl plugin is required but was not found.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        this.ledger = control.getLedger();
        this.mintedCrystalKey = control.getMintedCrystalKey();
        this.beaconChecker = new BeaconProximityChecker(getConfig().getInt("redeemer.beacon-radius", 33));

        ConfigurationSection walletSection = getConfig().getConfigurationSection("wallet");
        this.payoutService = HttpCryptoPayoutService.fromConfig(walletSection, getLogger());
        if (this.payoutService == null) {
            getLogger().severe("Unable to initialise payout service from configuration. Disabling plugin.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        PluginCommand command = Objects.requireNonNull(getCommand("redeemer"), "redeemer command not registered");
        command.setExecutor(new RedeemerCommand(this, ledger, mintedCrystalKey, beaconChecker, payoutService, pendingRedemptions));
    }

    @Override
    public void onDisable() {
        pendingRedemptions.clear();
    }

    Logger getPluginLogger() {
        return getLogger();
    }
}
