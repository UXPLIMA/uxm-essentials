package com.uxplima.uxmessentials.security.domain;

import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public enum SecurityMessageKey implements MessageKey {
    SECURITY_2FA_SETUP_HEADER("security.2fa.setup-header"),
    SECURITY_2FA_SETUP_SECRET("security.2fa.setup-secret"),
    SECURITY_2FA_SETUP_URI("security.2fa.setup-uri"),
    SECURITY_2FA_SETUP_HINT("security.2fa.setup-hint"),
    SECURITY_2FA_ALREADY_ENROLLED("security.2fa.already-enrolled"),

    SECURITY_2FA_CONFIRM_USAGE("security.2fa.confirm-usage"),
    SECURITY_2FA_CONFIRM_NO_PENDING("security.2fa.confirm-no-pending"),
    SECURITY_2FA_CONFIRM_INVALID("security.2fa.confirm-invalid"),
    SECURITY_2FA_ENABLED("security.2fa.enabled"),

    SECURITY_2FA_DISABLE_USAGE("security.2fa.disable-usage"),
    SECURITY_2FA_DISABLE_NOT_ENROLLED("security.2fa.disable-not-enrolled"),
    SECURITY_2FA_DISABLE_INVALID("security.2fa.disable-invalid"),
    SECURITY_2FA_DISABLE_LOCKED_OUT("security.2fa.disable-locked-out"),
    SECURITY_2FA_DISABLED("security.2fa.disabled"),

    SECURITY_2FA_STATUS("security.2fa.status"),
    SECURITY_2FA_STATUS_NONE("security.2fa.status-none"),
    SECURITY_2FA_FEATURE_DISABLED("security.2fa.feature-disabled"),

    SECURITY_PIN_USAGE("security.pin.usage"),
    SECURITY_PIN_STATUS("security.pin.status"),
    SECURITY_PIN_STATUS_NONE("security.pin.status-none"),
    SECURITY_PIN_SET("security.pin.set"),
    SECURITY_PIN_ALREADY_SET("security.pin.already-set"),
    SECURITY_PIN_TOO_SHORT("security.pin.too-short"),
    SECURITY_PIN_TOO_LONG("security.pin.too-long"),
    SECURITY_PIN_NOT_NUMERIC("security.pin.not-numeric"),
    SECURITY_PIN_BLOCKED("security.pin.blocked"),

    SECURITY_PIN_CREATE_TITLE("security.pin.create-title"),
    SECURITY_PIN_CREATE_PROMPT("security.pin.create-prompt"),
    SECURITY_PIN_CREATE_CONFIRM("security.pin.create-confirm"),
    SECURITY_PIN_CREATE_ENTRY("security.pin.create-entry"),
    SECURITY_PIN_CONFIRM_ENTRY("security.pin.confirm-entry"),
    SECURITY_PIN_CREATE_MISMATCH("security.pin.create-mismatch"),
    SECURITY_PIN_CREATE_DONE("security.pin.create-done"),

    SECURITY_PIN_LOCK_DONE("security.pin.lock-done"),
    SECURITY_PIN_LOCK_NOT_SET("security.pin.lock-not-set"),
    SECURITY_PIN_FEATURE_DISABLED("security.pin.feature-disabled"),

    SECURITY_PIN_CHANGE_USAGE("security.pin.change-usage"),
    SECURITY_PIN_CHANGED("security.pin.changed"),

    SECURITY_PIN_REMOVE_USAGE("security.pin.remove-usage"),
    SECURITY_PIN_REMOVED("security.pin.removed"),
    SECURITY_PIN_NOT_SET("security.pin.not-set"),
    SECURITY_PIN_INVALID("security.pin.invalid"),
    SECURITY_PIN_LOCKED_OUT("security.pin.locked-out"),

    SECURITY_ADMIN_USAGE("security.admin.usage"),
    SECURITY_ADMIN_STATUS_HEADER("security.admin.status-header"),
    SECURITY_ADMIN_STATUS_TOTP("security.admin.status-totp"),
    SECURITY_ADMIN_STATUS_PIN("security.admin.status-pin"),
    SECURITY_ADMIN_STATUS_NONE("security.admin.status-none"),
    SECURITY_ADMIN_FORCE_USAGE("security.admin.force-usage"),
    SECURITY_ADMIN_FORCE_DONE("security.admin.force-done"),
    SECURITY_ADMIN_FORCE_NOT_ENROLLED("security.admin.force-not-enrolled"),
    SECURITY_ADMIN_RESET_USAGE("security.admin.reset-usage"),
    SECURITY_ADMIN_RESET_DONE("security.admin.reset-done"),
    SECURITY_ADMIN_PROXY_FORGOTTEN("security.admin.proxy-forgotten"),
    SECURITY_ADMIN_RESET_NOTHING("security.admin.reset-nothing"),

    SECURITY_VERIFY_PROMPT("security.verify.prompt"),
    SECURITY_VERIFY_KEYPAD_TITLE("security.verify.keypad-title"),
    SECURITY_VERIFY_KEYPAD_DIGIT("security.verify.keypad-digit"),
    SECURITY_VERIFY_KEYPAD_CLEAR("security.verify.keypad-clear"),
    SECURITY_VERIFY_KEYPAD_SUBMIT("security.verify.keypad-submit"),
    SECURITY_VERIFY_KEYPAD_ENTRY("security.verify.keypad-entry"),
    SECURITY_VERIFY_KEYPAD_TOTP("security.verify.keypad-totp"),
    SECURITY_VERIFY_TOTP_PROMPT("security.verify.totp-prompt"),
    SECURITY_VERIFY_ENTRY_PROMPT("security.verify.entry-prompt"),
    SECURITY_VERIFY_SUCCESS("security.verify.success"),
    SECURITY_VERIFY_FAILED("security.verify.failed"),
    SECURITY_VERIFY_MUST_VERIFY("security.verify.must-verify"),
    SECURITY_VERIFY_LOCKED_OUT("security.verify.locked-out"),
    SECURITY_VERIFY_UNAVAILABLE("security.verify.unavailable"),
    SECURITY_VERIFY_TIMED_OUT("security.verify.timed-out"),
    SECURITY_ACCESS_REVOKED("security.verify.access-revoked"),

    SECURITY_VERIFY_TITLE("security.verify.title"),
    SECURITY_VERIFY_SUBTITLE("security.verify.subtitle"),
    SECURITY_VERIFY_SUCCESS_TITLE("security.verify.success-title"),
    SECURITY_VERIFY_SUCCESS_SUBTITLE("security.verify.success-subtitle"),
    SECURITY_VERIFY_FAILED_TITLE("security.verify.failed-title"),
    SECURITY_VERIFY_FAILED_SUBTITLE("security.verify.failed-subtitle"),

    SECURITY_VERIFY_LOCKOUT_BAN_REASON("security.verify.lockout-ban-reason"),

    SECURITY_REAUTH_REQUIRED("security.reauth.required"),
    SECURITY_REAUTH_SUCCESS("security.reauth.success"),
    SECURITY_REAUTH_FAILED("security.reauth.failed"),
    SECURITY_REAUTH_LOCKED_OUT("security.reauth.locked-out"),

    SECURITY_OPERATORS_NOT_ALLOWED("security.operators.not-allowed"),
    SECURITY_OPERATORS_REFUSED("security.operators.refused"),
    SECURITY_OPERATORS_OTHER_SPELLING("security.operators.other-spelling"),

    SECURITY_ALTS_HEADER("security.alts.header"),
    SECURITY_ALTS_ENTRY("security.alts.entry"),
    SECURITY_ALTS_NONE("security.alts.none"),
    SECURITY_ALTS_NOTIFY("security.alts.notify"),
    SECURITY_ALTS_KICKED("security.alts.kicked"),

    SECURITY_CLIENT_INFO("security.client.info"),
    SECURITY_CLIENT_UNKNOWN("security.client.unknown"),
    SECURITY_CLIENT_FLAGGED("security.client.flagged"),
    SECURITY_CLIENT_BLOCKED("security.client.blocked");

    private final String key;

    SecurityMessageKey(String key) {
        this.key = key;
    }

    @Override
    public String key() {
        return key;
    }
}
