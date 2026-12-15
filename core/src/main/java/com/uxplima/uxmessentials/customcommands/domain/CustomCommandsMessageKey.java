package com.uxplima.uxmessentials.customcommands.domain;

import com.uxplima.uxmessentials.shared.domain.message.MessageKey;

public enum CustomCommandsMessageKey implements MessageKey {
    CUSTOMCOMMAND_CONSOLE_DENIED("customcommand.console-denied"),

    CUSTOMCOMMAND_NO_PERMISSION("customcommand.no-permission"),

    CUSTOMCOMMAND_DEPTH_EXCEEDED("customcommand.depth-exceeded"),

    CUSTOMCOMMAND_REQUIREMENTS_FAILED("customcommand.requirements-failed"),

    CUSTOMCOMMAND_ON_COOLDOWN("customcommand.on-cooldown"),

    CUSTOMCOMMAND_WARMUP_STARTED("customcommand.warmup-started"),

    CUSTOMCOMMAND_WARMUP_CANCELLED("customcommand.warmup-cancelled"),

    CUSTOMCOMMAND_WARMUP_REPLACED("customcommand.warmup-replaced"),

    CUSTOMCOMMAND_CANNOT_AFFORD("customcommand.cannot-afford"),

    CUSTOMCOMMAND_COST_UNAVAILABLE("customcommand.cost-unavailable"),

    CUSTOMCOMMAND_ARGUMENT_REFUSED("customcommand.argument-refused"),

    CUSTOMCOMMAND_ARGUMENT_REFUSED_TEXT("customcommand.argument-refused-text"),

    CUSTOMCOMMAND_LIST_HEADER("customcommand.list.header"),

    CUSTOMCOMMAND_LIST_ENTRY("customcommand.list.entry"),

    CUSTOMCOMMAND_LIST_EMPTY("customcommand.list.empty"),

    CUSTOMCOMMAND_LIST_WARNING("customcommand.list.warning"),

    CUSTOMCOMMAND_NOT_FOUND("customcommand.not-found"),

    CUSTOMCOMMAND_INFO_HEADER("customcommand.info.header"),

    CUSTOMCOMMAND_INFO_GATES("customcommand.info.gates"),

    CUSTOMCOMMAND_INFO_ARGUMENT("customcommand.info.argument"),

    CUSTOMCOMMAND_INFO_CHAIN("customcommand.info.chain"),

    CUSTOMCOMMAND_RELOADED("customcommand.reloaded"),

    CUSTOMCOMMAND_RELOADED_ONE("customcommand.reloaded-one"),

    CUSTOMCOMMAND_RUN_DISPATCHED("customcommand.run.dispatched"),

    CUSTOMCOMMAND_RUN_OTHERS_DENIED("customcommand.run.others-denied"),

    CUSTOMCOMMAND_TEST_PASSED("customcommand.test.passed"),

    CUSTOMCOMMAND_TEST_BLOCKED("customcommand.test.blocked"),

    CUSTOMCOMMAND_DELETED("customcommand.deleted"),

    CUSTOMCOMMAND_DELETE_CONFIRM("customcommand.delete-confirm"),

    CUSTOMCOMMAND_WRITE_FAILED("customcommand.write-failed"),

    CUSTOMCOMMAND_ALREADY_EXISTS("customcommand.already-exists"),

    CUSTOMCOMMAND_WIZARD_INVALID("customcommand.wizard.invalid"),

    CUSTOMCOMMAND_WIZARD_START("customcommand.wizard.start"),

    CUSTOMCOMMAND_WIZARD_NAME("customcommand.wizard.name"),

    CUSTOMCOMMAND_WIZARD_ALIASES("customcommand.wizard.aliases"),

    CUSTOMCOMMAND_WIZARD_LOCALIZED("customcommand.wizard.localized"),

    CUSTOMCOMMAND_WIZARD_PERMISSION("customcommand.wizard.permission"),

    CUSTOMCOMMAND_WIZARD_CONSOLE("customcommand.wizard.console"),

    CUSTOMCOMMAND_WIZARD_ARGUMENT("customcommand.wizard.argument"),

    CUSTOMCOMMAND_WIZARD_ACTION("customcommand.wizard.action"),

    CUSTOMCOMMAND_WIZARD_PREVIEW("customcommand.wizard.preview"),

    CUSTOMCOMMAND_WIZARD_SAVED("customcommand.wizard.saved"),

    CUSTOMCOMMAND_WIZARD_CANCELLED("customcommand.wizard.cancelled"),

    CUSTOMCOMMAND_RESTART_REQUIRED("customcommand.restart-required"),

    CUSTOMCOMMAND_USAGE("customcommand.usage");

    private final String key;

    CustomCommandsMessageKey(String key) {
        this.key = key;
    }

    @Override
    public String key() {
        return key;
    }
}
