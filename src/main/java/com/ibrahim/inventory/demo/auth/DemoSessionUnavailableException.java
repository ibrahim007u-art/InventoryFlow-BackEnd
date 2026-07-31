package com.ibrahim.inventory.demo.auth;

/**
 * Safe public exception used when the demo feature is
 * disabled or its permanent database configuration is
 * inconsistent.
 *
 * Internal account IDs, emails, passwords and configuration
 * details are deliberately not exposed to the caller.
 */
public class DemoSessionUnavailableException
        extends RuntimeException {

    private static final String SAFE_MESSAGE =
            "Public demo is temporarily unavailable";

    public DemoSessionUnavailableException() {
        super(SAFE_MESSAGE);
    }
}