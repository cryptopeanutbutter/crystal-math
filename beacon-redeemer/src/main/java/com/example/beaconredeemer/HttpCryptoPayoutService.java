package com.example.beaconredeemer;

import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;
import org.bukkit.configuration.ConfigurationSection;

final class HttpCryptoPayoutService implements CryptoPayoutService {

    private final HttpClient httpClient;
    private final URI endpoint;
    private final String authToken;
    private final String adminWallet;
    private final String assetSymbol;
    private final double payoutAmount;
    private final Duration timeout;
    private final Logger logger;

    private HttpCryptoPayoutService(URI endpoint,
                                    String authToken,
                                    String adminWallet,
                                    String assetSymbol,
                                    double payoutAmount,
                                    Duration timeout,
                                    Logger logger) {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(timeout)
                .build();
        this.endpoint = endpoint;
        this.authToken = authToken;
        this.adminWallet = adminWallet;
        this.assetSymbol = assetSymbol;
        this.payoutAmount = payoutAmount;
        this.timeout = timeout;
        this.logger = logger;
    }

    static HttpCryptoPayoutService fromConfig(ConfigurationSection section, Logger logger) {
        if (section == null) {
            if (logger != null) {
                logger.severe("wallet configuration section is missing");
            }
            return null;
        }

        String endpointValue = section.getString("endpoint", "").trim();
        if (endpointValue.isEmpty()) {
            logger.severe("wallet.endpoint is required");
            return null;
        }

        URI endpoint;
        try {
            endpoint = new URI(endpointValue);
        } catch (URISyntaxException ex) {
            logger.log(java.util.logging.Level.SEVERE, "Invalid wallet.endpoint URI", ex);
            return null;
        }

        String adminWallet = section.getString("admin-wallet", "").trim();
        if (adminWallet.isEmpty()) {
            logger.severe("wallet.admin-wallet is required");
            return null;
        }

        String assetSymbol = section.getString("asset-symbol", "").trim();
        if (assetSymbol.isEmpty()) {
            logger.severe("wallet.asset-symbol is required");
            return null;
        }

        double payoutAmount = section.getDouble("payout-amount", 0.0d);
        if (payoutAmount <= 0.0d) {
            logger.severe("wallet.payout-amount must be greater than zero");
            return null;
        }

        int timeoutSeconds = section.getInt("timeout-seconds", 15);
        Duration timeout = Duration.ofSeconds(Math.max(timeoutSeconds, 5));
        String authToken = section.getString("auth-token", "").trim();

        return new HttpCryptoPayoutService(endpoint, authToken, adminWallet, assetSymbol, payoutAmount, timeout, logger);
    }

    @Override
    public CompletableFuture<PayoutResult> sendPayout(UUID ledgerId, UUID playerId, String playerName) {
        Objects.requireNonNull(ledgerId, "ledgerId");
        Objects.requireNonNull(playerId, "playerId");
        Objects.requireNonNull(playerName, "playerName");

        String payload = buildPayload(ledgerId, playerId, playerName);
        HttpRequest.Builder builder = HttpRequest.newBuilder(endpoint)
                .timeout(timeout)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload));

        if (!authToken.isEmpty()) {
            builder.header("Authorization", "Bearer " + authToken);
        }

        HttpRequest request = builder.build();

        return httpClient.sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .handle((response, error) -> {
                    if (error != null) {
                        logger.warning("Failed to send payout for ledger " + ledgerId + ": " + error.getMessage());
                        return new PayoutResult(false, -1, error.getMessage());
                    }

                    boolean success = response.statusCode() >= 200 && response.statusCode() < 300;
                    if (!success) {
                        logger.warning("Payout request for ledger " + ledgerId + " returned status " + response.statusCode());
                    }
                    return new PayoutResult(success, response.statusCode(), response.body());
                });
    }

    private String buildPayload(UUID ledgerId, UUID playerId, String playerName) {
        String escapedPlayer = escapeJson(playerName);
        return String.format(Locale.ROOT,
                "{\"ledgerId\":\"%s\",\"playerId\":\"%s\",\"playerName\":\"%s\",\"adminWallet\":\"%s\",\"asset\":\"%s\",\"amount\":%.8f}",
                ledgerId,
                playerId,
                escapedPlayer,
                escapeJson(adminWallet),
                escapeJson(assetSymbol),
                payoutAmount);
    }

    private String escapeJson(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
