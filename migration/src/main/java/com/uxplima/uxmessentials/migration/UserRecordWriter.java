package com.uxplima.uxmessentials.migration;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.function.UnaryOperator;

import com.uxplima.uxmessentials.economy.application.port.WalletRepository;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.Money;
import com.uxplima.uxmessentials.homes.application.port.HomeRepository;
import com.uxplima.uxmessentials.homes.domain.Home;
import com.uxplima.uxmessentials.homes.domain.HomeSet;
import com.uxplima.uxmessentials.kits.domain.KitId;
import com.uxplima.uxmessentials.messaging.application.port.MailRepository;
import com.uxplima.uxmessentials.messaging.domain.MailId;
import com.uxplima.uxmessentials.messaging.domain.MailItem;
import com.uxplima.uxmessentials.messaging.domain.MailSender;
import com.uxplima.uxmessentials.messaging.domain.MessageBody;
import com.uxplima.uxmessentials.migration.convert.map.ImportedMail;
import com.uxplima.uxmessentials.migration.convert.map.ImportedUser;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class UserRecordWriter {

    static final int SENDER_NAME_MAX = 16;

    private final HomeRepository homes;
    private final WalletRepository wallets;
    private final Optional<MailRepository> mail;
    private final KitClaimTarget kitClaims;
    private final Duration mailRetention;
    private final UnaryOperator<String> escapeText;
    private final Currency defaultCurrency;
    private final Clock clock;

    private final Object appendLock = new Object();

    public UserRecordWriter(
            HomeRepository homes,
            WalletRepository wallets,
            Optional<MailRepository> mail,
            KitClaimTarget kitClaims,
            Duration mailRetention,
            UnaryOperator<String> escapeText,
            Currency defaultCurrency,
            Clock clock) {
        this.homes = Objects.requireNonNull(homes, "homes");
        this.wallets = Objects.requireNonNull(wallets, "wallets");
        this.mail = Objects.requireNonNull(mail, "mail");
        this.kitClaims = Objects.requireNonNull(kitClaims, "kitClaims");
        this.mailRetention = Objects.requireNonNull(mailRetention, "mailRetention");
        this.escapeText = Objects.requireNonNull(escapeText, "escapeText");
        this.defaultCurrency = Objects.requireNonNull(defaultCurrency, "defaultCurrency");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    public RecordResult write(ImportedUser user, ImportOptions options) {
        return apply(user, options, true);
    }

    public RecordResult preview(ImportedUser user, ImportOptions options) {
        return apply(user, options, false);
    }

    private RecordResult apply(ImportedUser user, ImportOptions options, boolean live) {
        Objects.requireNonNull(user, "user");
        Objects.requireNonNull(options, "options");
        Tally tally = new Tally();
        writeHomes(user, options.onConflict(), live, tally);
        user.balance().ifPresent(balance -> writeBalance(user.owner(), balance, options.balancePolicy(), live, tally));
        writeMail(user, live, tally);
        writeKitClaims(user, live, tally);
        return tally.result();
    }

    private void writeHomes(ImportedUser user, ConflictPolicy policy, boolean live, Tally tally) {
        if (user.homes().isEmpty()) {
            return;
        }
        HomeSet existing = homes.load(user.owner());
        for (Home home : user.homes()) {
            boolean occupied = existing.find(home.slot()).isPresent();
            if (occupied && policy == ConflictPolicy.SKIP) {
                tally.homesKept++;
                continue;
            }
            if (live) {
                homes.save(home);
            }
            tally.homesWritten++;
            if (occupied) {
                tally.replaced++;
            }
        }
    }

    private void writeBalance(PlayerRef owner, BigDecimal raw, BalancePolicy policy, boolean live, Tally tally) {
        boolean present = hasBalance(owner);
        if (present && policy == BalancePolicy.SKIP_IF_PRESENT) {
            tally.balance = "kept";
            return;
        }
        if (live) {
            wallets.ensureOwner(owner);
            wallets.upsertBalance(owner, Money.of(defaultCurrency, raw));
        }
        tally.balance = "written";
        if (present) {
            tally.replaced++;
        }
    }

    private boolean hasBalance(PlayerRef owner) {
        return wallets.findByOwner(owner)
                .map(wallet -> wallet.balanceOf(defaultCurrency).amount().signum() != 0)
                .orElse(false);
    }

    private void writeMail(ImportedUser user, boolean live, Tally tally) {
        if (user.mail().isEmpty()) {
            return;
        }
        if (mail.isEmpty()) {
            tally.mailDisabled = user.mail().size();
            return;
        }
        MailRepository store = mail.get();
        Instant now = clock.instant();
        List<MailItem> unclaimed = new ArrayList<>(store.load(user.owner()).items());
        for (ImportedMail imported : user.mail()) {
            if (imported.expiresAt().filter(expiry -> !expiry.isAfter(now)).isPresent()) {
                tally.mailExpired++;
                continue;
            }
            if (pastRetention(imported, now)) {
                tally.mailPastRetention++;
                continue;
            }
            MailItem item = toItem(user.owner(), imported, now);
            if (claim(unclaimed, item, imported.sentAt().isPresent())) {
                tally.mailKept++;
                continue;
            }
            if (live) {
                synchronized (appendLock) {
                    store.append(item);
                }
            }
            tally.mailWritten++;
        }
    }

    private void writeKitClaims(ImportedUser user, boolean live, Tally tally) {
        if (user.kitClaims().isEmpty()) {
            return;
        }
        tally.kitClaimsKnown = true;
        Set<KitId> recorded = kitClaims.claimed(user.owner());
        for (Map.Entry<KitId, Instant> claim : user.kitClaims().entrySet()) {
            boolean landed = !recorded.contains(claim.getKey())
                    && (!live || kitClaims.record(user.owner(), claim.getKey(), claim.getValue()));
            if (landed) {
                tally.kitClaimsWritten++;
            } else {
                tally.kitClaimsKept++;
            }
        }
    }

    private boolean pastRetention(ImportedMail imported, Instant now) {
        if (mailRetention.isZero() || mailRetention.isNegative()) {
            return false;
        }
        return imported.sentAt()
                .filter(sent -> !sent.plus(mailRetention).isAfter(now))
                .isPresent();
    }

    private MailItem toItem(PlayerRef recipient, ImportedMail imported, Instant now) {
        MailSender sender = new MailSender(imported.senderId(), fitEscaped(imported.senderName(), SENDER_NAME_MAX));
        MessageBody body = MessageBody.of(fitEscaped(imported.text(), MessageBody.MAX_LENGTH));
        return new MailItem(
                MailId.UNASSIGNED, recipient, sender, body, imported.sentAt().orElse(now), imported.read());
    }

    private String fitEscaped(String text, int max) {
        String raw = cut(text, max);
        String escaped = escapeText.apply(raw);
        while (escaped.length() > max) {
            raw = cut(raw, raw.length() - Math.max(1, (escaped.length() - max + 1) / 2));
            escaped = escapeText.apply(raw);
        }
        return escaped;
    }

    private static String cut(String text, int length) {
        if (text.length() <= length) {
            return text;
        }
        int end = Math.max(0, length);
        if (end > 0 && Character.isHighSurrogate(text.charAt(end - 1))) {
            end--;
        }
        return text.substring(0, end);
    }

    private static boolean claim(List<MailItem> unclaimed, MailItem item, boolean dated) {
        Iterator<MailItem> candidates = unclaimed.iterator();
        while (candidates.hasNext()) {
            MailItem stored = candidates.next();
            if (stored.sender().equals(item.sender())
                    && stored.body().equals(item.body())
                    && (!dated || stored.sentAt().equals(item.sentAt()))) {
                candidates.remove();
                return true;
            }
        }
        return false;
    }

    private static final class Tally {
        private int homesWritten;
        private int homesKept;
        private String balance = "none";
        private int mailWritten;
        private int mailKept;
        private int mailExpired;
        private int mailDisabled;
        private int mailPastRetention;
        private boolean kitClaimsKnown;
        private int kitClaimsWritten;
        private int kitClaimsKept;
        private int replaced;

        RecordResult result() {
            List<String> notes = new ArrayList<>();
            notes.add("homes_written=" + homesWritten);
            notes.add("homes_kept=" + homesKept);
            notes.add("balance=" + balance);
            notes.add("mail_written=" + mailWritten);
            notes.add("mail_kept=" + mailKept);
            if (mailExpired > 0) {
                notes.add("mail_expired=" + mailExpired);
            }
            if (mailPastRetention > 0) {
                notes.add("mail_past_retention=" + mailPastRetention);
            }
            if (mailDisabled > 0) {
                notes.add("mail_skipped=messaging_disabled");
            }
            if (kitClaimsKnown) {
                notes.add("kit_claims_written=" + kitClaimsWritten);
                notes.add("kit_claims_kept=" + kitClaimsKept);
            }
            return new RecordResult(outcome(), notes);
        }

        private RecordOutcome outcome() {
            int written = homesWritten + mailWritten + kitClaimsWritten + ("written".equals(balance) ? 1 : 0);
            int heldBack = homesKept + mailDisabled + mailPastRetention + ("kept".equals(balance) ? 1 : 0);
            if (written == 0) {
                return RecordOutcome.SKIPPED;
            }
            if (heldBack > 0) {
                return RecordOutcome.PARTIAL;
            }
            return replaced > 0 ? RecordOutcome.OVERWRITTEN : RecordOutcome.WRITTEN;
        }
    }
}
