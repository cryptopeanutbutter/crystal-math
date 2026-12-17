package com.example.beaconredeemer;

public record PayoutResult(boolean success, int statusCode, String responseBody) {
}
