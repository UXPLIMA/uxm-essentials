package com.uxplima.uxmessentials.vaults.domain;

import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

import com.uxplima.uxmessentials.shared.domain.PlayerRef;
import com.uxplima.uxmessentials.vaults.domain.event.VaultContentsChanged;
import org.jspecify.annotations.Nullable;

public final class Vault {

    private static final int MAX_NAME_LENGTH = 256;

    private final VaultId id;
    private final VaultSize size;
    private final VaultContents contents;
    private final @Nullable String displayName;
    private final @Nullable String iconMaterial;
    private final Instant lastTouched;
    private final @Nullable VaultPayment paid;
    private final VaultStamp stamp;

    private Vault(
            VaultId id,
            VaultSize size,
            VaultContents contents,
            @Nullable String displayName,
            @Nullable String iconMaterial,
            Instant lastTouched,
            @Nullable VaultPayment paid,
            VaultStamp stamp) {
        this.id = id;
        this.size = size;
        this.contents = contents;
        this.displayName = displayName;
        this.iconMaterial = iconMaterial;
        this.lastTouched = lastTouched;
        this.paid = paid;
        this.stamp = stamp;
    }

    public static Vault of(
            VaultId id,
            VaultSize size,
            VaultContents contents,
            @Nullable String displayName,
            @Nullable String iconMaterial,
            Instant lastTouched) {
        return of(id, size, contents, displayName, iconMaterial, lastTouched, null);
    }

    public static Vault of(
            VaultId id,
            VaultSize size,
            VaultContents contents,
            @Nullable String displayName,
            @Nullable String iconMaterial,
            Instant lastTouched,
            @Nullable VaultPayment paid) {
        return of(id, size, contents, displayName, iconMaterial, lastTouched, paid, VaultStamp.UNRECORDED);
    }

    public static Vault of(
            VaultId id,
            VaultSize size,
            VaultContents contents,
            @Nullable String displayName,
            @Nullable String iconMaterial,
            Instant lastTouched,
            @Nullable VaultPayment paid,
            VaultStamp stamp) {
        return new Vault(
                Objects.requireNonNull(id, "id"),
                Objects.requireNonNull(size, "size"),
                Objects.requireNonNull(contents, "contents"),
                displayName,
                iconMaterial,
                Objects.requireNonNull(lastTouched, "lastTouched"),
                paid,
                Objects.requireNonNull(stamp, "stamp"));
    }

    public static Vault allocate(VaultId id, VaultSize size, Instant at) {
        return allocate(id, size, at, null);
    }

    public static Vault allocate(VaultId id, VaultSize size, Instant at, @Nullable VaultPayment paid) {
        return of(
                id,
                size,
                VaultContents.empty(),
                null,
                null,
                Objects.requireNonNull(at, "at"),
                paid,
                VaultStamp.newRow());
    }

    public VaultId id() {
        return id;
    }

    public java.util.UUID owner() {
        return id.owner();
    }

    public int index() {
        return id.index();
    }

    public VaultSize size() {
        return size;
    }

    public VaultContents contents() {
        return contents;
    }

    public @Nullable String displayName() {
        return displayName;
    }

    public @Nullable String iconMaterial() {
        return iconMaterial;
    }

    public Instant lastTouched() {
        return lastTouched;
    }

    public Optional<VaultPayment> paid() {
        return Optional.ofNullable(paid);
    }

    public Vault openedAt(VaultSize newSize) {
        Objects.requireNonNull(newSize, "newSize");
        return newSize.equals(size)
                ? this
                : new Vault(id, newSize, contents, displayName, iconMaterial, lastTouched, paid, stamp);
    }

    public Vault withContentsOf(Vault written, VaultStamp stamp) {
        Objects.requireNonNull(written, "written");
        Objects.requireNonNull(stamp, "stamp");
        if (!written.id.equals(id)) {
            throw new IllegalArgumentException("a different vault: " + written.id + " is not " + id);
        }
        return new Vault(
                id, written.size, written.contents, displayName, iconMaterial, written.lastTouched, paid, stamp);
    }

    public VaultStamp stamp() {
        return stamp;
    }

    public Vault renamedTo(@Nullable String name) {
        if (name != null && name.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException("vault name exceeds " + MAX_NAME_LENGTH + " chars: " + name.length());
        }
        return new Vault(id, size, contents, name, iconMaterial, lastTouched, paid, stamp);
    }

    public Vault iconSet(@Nullable String materialName) {
        return new Vault(id, size, contents, displayName, materialName, lastTouched, paid, stamp);
    }

    public Change withContents(PlayerRef owner, VaultContents newContents, Instant at) {
        Objects.requireNonNull(owner, "owner");
        Objects.requireNonNull(newContents, "newContents");
        Objects.requireNonNull(at, "at");
        Vault saved = new Vault(id, size, newContents, displayName, iconMaterial, at, paid, stamp);
        return new Change(saved, new VaultContentsChanged(owner, index(), at));
    }

    public record Change(Vault result, VaultContentsChanged event) {

        public Change {
            Objects.requireNonNull(result, "result");
            Objects.requireNonNull(event, "event");
        }
    }
}
