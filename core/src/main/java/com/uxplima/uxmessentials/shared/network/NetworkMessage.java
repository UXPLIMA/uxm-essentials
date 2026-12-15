package com.uxplima.uxmessentials.shared.network;

public sealed interface NetworkMessage
        permits BalanceChanged,
                HomeChanged,
                WarpChanged,
                VaultChanged,
                BanChanged,
                MuteChanged,
                PlayerWarpChanged,
                HologramChanged,
                NpcChanged,
                IgnoreChanged,
                ServerPing,
                VotePartyFired,
                VoteCounterChanged,
                TradeSignalFrame,
                VanishStateChanged,
                GuardChanged,
                IpBanChanged,
                RankChanged,
                PresenceChanged,
                PresenceSnapshot,
                PrivateMessageFrame,
                PrivateMessageAnswerFrame,
                HelpOpFrame,
                StaffChatFrame,
                JailChanged,
                JailHopFailed,
                TeleportRequestFrame,
                TeleportAnswerFrame,
                StaffTeleportFrame,
                WorldChanged,
                FreezeChanged,
                FreezeReset,
                AllBalancesChanged,
                PermissionQueryFrame,
                ProxyConnectionFrame,
                PlayerSkinChanged,
                PlayerSettingsChanged,
                MailArrivedFrame,
                RankActionsKept,
                InventoryRestoreKept,
                BroadcastFrame,
                VoteRewardsQueued,
                StaffActionFrame,
                PlayerNoticesKept,
                BedrockPresenceFrame,
                BedrockFormRequestFrame,
                BedrockFormAnswerFrame {

    String originServer();

    MessageType type();

    enum MessageType {
        BALANCE_CHANGED(1),
        HOME_CHANGED(2),
        WARP_CHANGED(3),
        VAULT_CHANGED(4),
        SERVER_PING(5),
        VOTE_PARTY_FIRED(6),
        VOTE_COUNTER_CHANGED(7),
        BAN_CHANGED(8),
        MUTE_CHANGED(9),
        PLAYER_WARP_CHANGED(10),
        HOLOGRAM_CHANGED(11),
        NPC_CHANGED(12),
        IGNORE_CHANGED(13),
        TRADE_SIGNAL(14),
        VANISH_STATE_CHANGED(15),
        GUARD_CHANGED(16),
        RANK_CHANGED(17),
        IP_BAN_CHANGED(18),
        PRESENCE_CHANGED(19),
        PRESENCE_SNAPSHOT(20),
        PRIVATE_MESSAGE(21),
        PRIVATE_MESSAGE_ANSWER(22),
        HELP_OP(23),
        STAFF_CHAT(24),
        TELEPORT_REQUEST(25),
        TELEPORT_ANSWER(26),
        STAFF_TELEPORT(27),
        JAIL_CHANGED(28),
        JAIL_HOP_FAILED(29),
        WORLD_CHANGED(30),
        FREEZE_CHANGED(31),
        FREEZE_RESET(32),
        ALL_BALANCES_CHANGED(33),
        PERMISSION_QUERY(34),
        PROXY_CONNECTION(35),
        PLAYER_SKIN_CHANGED(36),
        PLAYER_SETTINGS_CHANGED(37),
        MAIL_ARRIVED(38),
        RANK_ACTIONS_KEPT(39),
        INVENTORY_RESTORE_KEPT(40),
        BEDROCK_PRESENCE(41),
        BEDROCK_FORM_REQUEST(42),
        BROADCAST(43),
        VOTE_REWARDS_QUEUED(44),
        STAFF_ACTION(45),
        PLAYER_NOTICES_KEPT(46),
        BEDROCK_FORM_ANSWER(47);

        private final byte wireTag;

        MessageType(int wireTag) {
            this.wireTag = (byte) wireTag;
        }

        public byte wireTag() {
            return wireTag;
        }

        public static MessageType fromWireTag(byte wireTag) {
            for (MessageType type : values()) {
                if (type.wireTag == wireTag) {
                    return type;
                }
            }
            throw new UnknownMessageTypeException(wireTag);
        }
    }
}
