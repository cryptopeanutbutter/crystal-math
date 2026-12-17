package com.example.beaconredeemer;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

public interface CryptoPayoutService {

    CompletableFuture<PayoutResult> sendPayout(UUID ledgerId, UUID playerId, String playerName);
}
