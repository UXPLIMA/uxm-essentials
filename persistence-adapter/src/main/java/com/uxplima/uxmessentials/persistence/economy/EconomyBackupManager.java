package com.uxplima.uxmessentials.persistence.economy;

import static com.uxplima.uxmessentials.persistence.jooq.tables.EconomyOwners.ECONOMY_OWNERS;
import static com.uxplima.uxmessentials.persistence.jooq.tables.WalletBalances.WALLET_BALANCES;

import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.stream.Collectors;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import com.uxplima.uxmessentials.economy.application.port.WalletRepository;
import com.uxplima.uxmessentials.economy.domain.Currency;
import com.uxplima.uxmessentials.economy.domain.CurrencyId;
import com.uxplima.uxmessentials.economy.domain.CurrencyRegistry;
import com.uxplima.uxmessentials.persistence.runtime.ColumnFit;
import com.uxplima.uxmessentials.persistence.runtime.JooqRepository;
import com.uxplima.uxmessentials.persistence.runtime.PersistenceException;
import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import org.jooq.DSLContext;
import org.jspecify.annotations.NullMarked;

@NullMarked
public final class EconomyBackupManager extends JooqRepository {

    private final WalletRepository walletRepository;
    private final CurrencyRegistry currencies;
    private final File backupDir;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private final DateTimeFormatter dateFormat =
            DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm-ss").withZone(ZoneId.systemDefault());

    public EconomyBackupManager(
            DSLContext dsl, WalletRepository walletRepository, CurrencyRegistry currencies, File dataFolder) {
        super(dsl);
        this.walletRepository = Objects.requireNonNull(walletRepository, "walletRepository");
        this.currencies = Objects.requireNonNull(currencies, "currencies");
        Objects.requireNonNull(dataFolder, "dataFolder");
        this.backupDir = new File(dataFolder, "backups/economy");
        ensureBackupDir();
    }

    public String backupAll() throws IOException {
        ensureBackupDir();
        Map<String, Map<String, BigDecimal>> backupData = readAllBalances();

        String timestamp = dateFormat.format(Instant.now());
        File backupFile = new File(backupDir, "backup_" + timestamp + ".json");
        try (java.io.Writer writer = Files.newBufferedWriter(backupFile.toPath(), StandardCharsets.UTF_8)) {
            gson.toJson(backupData, writer);
        }
        return timestamp;
    }

    public String exportCsv() throws IOException {
        ensureBackupDir();
        Map<String, Map<String, BigDecimal>> data = readAllBalances();
        String name = "export_" + dateFormat.format(Instant.now()) + ".csv";
        File file = new File(backupDir, name);
        try (java.io.Writer writer = Files.newBufferedWriter(file.toPath(), StandardCharsets.UTF_8)) {
            writer.write("owner,currency,balance\n");
            for (Map.Entry<String, Map<String, BigDecimal>> owner : data.entrySet()) {
                for (Map.Entry<String, BigDecimal> entry : owner.getValue().entrySet()) {
                    writer.write(owner.getKey() + "," + entry.getKey() + ","
                            + entry.getValue().toPlainString() + "\n");
                }
            }
        }
        return name;
    }

    public boolean restorePlayer(PlayerRef player, String timestamp) throws IOException {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(timestamp, "timestamp");
        File backupFile = new File(backupDir, "backup_" + timestamp + ".json");
        if (!backupFile.exists()) {
            return false;
        }

        Map<String, Map<String, BigDecimal>> backupData = readBackupFile(backupFile);
        if (backupData == null) {
            return false;
        }

        Map<String, BigDecimal> ownerBalances = backupData.get(player.uuid().toString());
        if (ownerBalances == null) {
            return false;
        }

        applyBalances(player, ownerBalances);
        return true;
    }

    public List<String> getBackupDates() {
        if (!backupDir.exists()) {
            return List.of();
        }
        File[] files = backupDir.listFiles((dir, name) -> name.startsWith("backup_") && name.endsWith(".json"));
        if (files == null) {
            return List.of();
        }
        return Arrays.stream(files)
                .map(f -> f.getName().replace("backup_", "").replace(".json", ""))
                .sorted(Comparator.reverseOrder())
                .collect(Collectors.toList());
    }

    private Map<String, Map<String, BigDecimal>> readAllBalances() {
        return read(dsl -> {
            Map<String, Map<String, BigDecimal>> data = new HashMap<>();
            try (var rows = dsl.select(WALLET_BALANCES.OWNER, WALLET_BALANCES.CURRENCY, WALLET_BALANCES.AMOUNT)
                    .from(WALLET_BALANCES)
                    .fetchStream()) {
                rows.forEach(row -> data.computeIfAbsent(row.get(WALLET_BALANCES.OWNER), k -> new HashMap<>())
                        .put(row.get(WALLET_BALANCES.CURRENCY), row.get(WALLET_BALANCES.AMOUNT)));
            }
            return data;
        });
    }

    private void applyBalances(PlayerRef player, Map<String, BigDecimal> ownerBalances) {
        write(dsl -> {
            upsertOwner(dsl, player);
            for (Map.Entry<String, BigDecimal> entry : ownerBalances.entrySet()) {
                Optional<Currency> currency = currencies.find(CurrencyId.of(entry.getKey()));
                if (currency.isPresent()) {
                    setBalance(dsl, player, entry.getKey(), entry.getValue());
                }
            }
            return null;
        });
        walletRepository.ensureOwner(player);
    }

    private void upsertOwner(DSLContext dsl, PlayerRef player) {
        dsl.insertInto(ECONOMY_OWNERS)
                .set(ECONOMY_OWNERS.OWNER, player.uuid().toString())
                .set(ECONOMY_OWNERS.NAME, ownerName(player))
                .set(ECONOMY_OWNERS.CREATED_AT, Instant.now().toEpochMilli())
                .onConflict(ECONOMY_OWNERS.OWNER)
                .doNothing()
                .execute();
    }

    private void setBalance(DSLContext dsl, PlayerRef player, String currencyId, BigDecimal amount) {
        dsl.insertInto(WALLET_BALANCES)
                .set(WALLET_BALANCES.OWNER, player.uuid().toString())
                .set(WALLET_BALANCES.CURRENCY, currencyId)
                .set(WALLET_BALANCES.AMOUNT, amount)
                .onConflict(WALLET_BALANCES.OWNER, WALLET_BALANCES.CURRENCY)
                .doUpdate()
                .set(WALLET_BALANCES.AMOUNT, amount)
                .execute();
    }

    private Map<String, Map<String, BigDecimal>> readBackupFile(File backupFile) throws IOException {
        try (java.io.Reader reader = Files.newBufferedReader(backupFile.toPath(), StandardCharsets.UTF_8)) {
            return gson.fromJson(reader, new TypeToken<Map<String, Map<String, BigDecimal>>>() {}.getType());
        }
    }

    private void ensureBackupDir() {
        if (!backupDir.exists() && !backupDir.mkdirs() && !backupDir.isDirectory()) {
            throw new PersistenceException("failed to create economy backup directory: " + backupDir.getAbsolutePath());
        }
    }

    private static String ownerName(PlayerRef owner) {
        return ColumnFit.name(ECONOMY_OWNERS.NAME, owner.name());
    }
}
