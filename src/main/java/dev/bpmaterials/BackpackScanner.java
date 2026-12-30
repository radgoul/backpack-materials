package dev.bpmaterials;

import fi.dy.masa.malilib.util.ItemType;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.extensions.ICommonPacketListener;
import net.neoforged.neoforge.network.PacketDistributor;
import net.p3pp3rf1y.sophisticatedbackpacks.backpack.BackpackItem;
import net.p3pp3rf1y.sophisticatedbackpacks.network.RequestBackpackInventoryContentsPayload;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import net.p3pp3rf1y.sophisticatedcore.util.CodecHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Works out what is inside the backpacks the local player carries, using only data the server has
 * already sent to this client. Never moves items and never touches Sophisticated Backpacks' own
 * client-side storage.
 *
 * Contents come from the server's reply to {@link RequestBackpackInventoryContentsPayload}: the same
 * packet Sophisticated Backpacks' own shift tooltip sends. Replies are captured by
 * {@code BackpackContentsPayloadMixin} and kept here.
 */
public final class BackpackScanner {
    private BackpackScanner() {
    }

    /** At most this many requests in any one-second window, for all backpacks together. */
    private static final int MAX_REQUESTS_PER_SECOND = 4;
    /** Smallest gap between two requests for a backpack marked dirty (just closed, so contents changed). */
    private static final long MIN_GAP_DIRTY_REQUEST_MS = 2000;

    /** A reply from the server: when it arrived and the "inventory" tag it carried (null means none, so empty). */
    private record Reply(long receivedMs, CompoundTag inventory) {
    }

    private static final Map<UUID, Reply> REPLIES = new ConcurrentHashMap<>();
    private static final Map<UUID, Long> LAST_REQUEST_MS = new HashMap<>();
    private static final Set<UUID> DIRTY = new HashSet<>();
    private static final Map<UUID, List<ItemStack>> PARSED = new HashMap<>();
    private static long windowStartMs;
    private static int requestsInWindow;
    private static volatile boolean refreshWanted;

    /** What the last count found. Read by the GUI. */
    public record Snapshot(Object2IntOpenHashMap<ItemType> inBackpacks, int backpacks, int counted, int unknown,
                           int outdated, int linked, int withNested, long oldestDataAgeMs) {
        public static final Snapshot EMPTY = new Snapshot(new Object2IntOpenHashMap<>(), 0, 0, 0, 0, 0, 0, 0);

        public int countFor(ItemStack stack) {
            return inBackpacks.getInt(new ItemType(stack, false, false));
        }
    }

    private static volatile Snapshot last = Snapshot.EMPTY;

    public static Snapshot last() {
        return last;
    }

    // ---------------------------------------------------------------- replies

    /** Called on the client main thread when a BackpackContentsPayload arrives, before Sophisticated Backpacks handles it. */
    public static void onContentsPayload(UUID uuid, CompoundTag contents) {
        if (uuid == null || contents == null) {
            return;
        }
        // The same payload type is also pushed when a backpack screen opens, with only settings data and
        // no item list. A reply to an inventory request carries nothing but "inventory" and/or
        // "upgradeInventory" (possibly nothing at all for an empty backpack). Only that kind tells us the items.
        boolean isInventoryReply = contents.contains("inventory", Tag.TAG_COMPOUND);
        if (!isInventoryReply) {
            isInventoryReply = true;
            for (String key : contents.getAllKeys()) {
                if (!key.equals("upgradeInventory")) {
                    isInventoryReply = false;
                    break;
                }
            }
        }
        if (!isInventoryReply) {
            return;
        }
        CompoundTag inv = contents.contains("inventory", Tag.TAG_COMPOUND) ? contents.getCompound("inventory").copy() : null;
        REPLIES.put(uuid, new Reply(System.currentTimeMillis(), inv));
        synchronized (PARSED) {
            PARSED.remove(uuid);
        }
        synchronized (DIRTY) {
            DIRTY.remove(uuid);
        }
        refreshWanted = true;
    }

    /** Marks every known backpack as possibly changed, e.g. after a backpack screen was closed. */
    public static void markAllDirty() {
        synchronized (DIRTY) {
            DIRTY.addAll(REPLIES.keySet());
        }
        refreshWanted = true;
    }

    public static boolean takeRefreshWanted() {
        boolean r = refreshWanted;
        refreshWanted = false;
        return r;
    }

    public static void clearAll() {
        REPLIES.clear();
        synchronized (PARSED) {
            PARSED.clear();
        }
        synchronized (DIRTY) {
            DIRTY.clear();
        }
        LAST_REQUEST_MS.clear();
        windowStartMs = 0;
        requestsInWindow = 0;
        last = Snapshot.EMPTY;
    }

    // ---------------------------------------------------------------- counting

    /**
     * Adds the contents of the player's carried backpacks to {@code counts} (Forgematica's own inventory
     * count map, keyed the same way: {@code new ItemType(stack, true, false)}).
     */
    public static void addBackpackCounts(Object2IntOpenHashMap<ItemType> counts, Player player) {
        if (!Config.ENABLED.get()) {
            last = Snapshot.EMPTY;
            return;
        }
        long now = System.currentTimeMillis();
        long refreshMs = Config.REFRESH_SECONDS.get() * 1000L;
        long outdatedMs = refreshMs * 2;

        List<ItemStack> carried = new ArrayList<>();
        var inv = player.getInventory();
        for (int i = 0; i < inv.getContainerSize(); i++) {
            carried.add(inv.getItem(i)); // main inventory, armor and offhand
        }
        if (ModList.get().isLoaded("curios")) {
            CuriosCompat.addEquipped(player, carried);
        }

        Object2IntOpenHashMap<ItemType> inBackpacks = new Object2IntOpenHashMap<>();
        Set<UUID> seen = new HashSet<>();
        int backpacks = 0, counted = 0, unknown = 0, outdated = 0, linked = 0, withNested = 0;
        long oldestAge = 0;
        RegistryAccess registries = player.registryAccess();

        for (ItemStack stack : carried) {
            if (stack.isEmpty() || !(stack.getItem() instanceof BackpackItem)) {
                continue;
            }
            backpacks++;
            if (BackpackItem.getLinkedStorageEndpointRole(stack).isPresent()) {
                linked++; // contents live in a linked storage group: not supported
                continue;
            }
            UUID uuid = stack.get(ModCoreDataComponents.STORAGE_UUID.get());
            if (uuid == null) {
                // The server gives a backpack its storage id when it first stores something in it, and syncs
                // it on the item. No id means nothing has ever been stored, so this backpack is empty.
                counted++;
                continue;
            }
            if (!seen.add(uuid)) {
                continue;
            }
            Reply reply = REPLIES.get(uuid);
            boolean dirty;
            synchronized (DIRTY) {
                dirty = DIRTY.contains(uuid);
            }
            if (reply == null) {
                unknown++;
                maybeRequest(uuid, now, refreshMs, false);
                continue;
            }
            long age = now - reply.receivedMs();
            if (dirty || age > outdatedMs) {
                outdated++;
            }
            if (dirty || age > refreshMs) {
                maybeRequest(uuid, now, refreshMs, dirty);
            }
            oldestAge = Math.max(oldestAge, age);
            counted++;

            boolean nested = false;
            for (ItemStack content : parse(uuid, reply, registries)) {
                if (content.getItem() instanceof BackpackItem) {
                    nested = true; // counted as an item, but never opened
                }
                inBackpacks.addTo(new ItemType(content, true, false), content.getCount());
            }
            if (nested) {
                withNested++;
            }
        }

        for (var e : inBackpacks.object2IntEntrySet()) {
            counts.addTo(e.getKey(), e.getIntValue());
        }
        last = new Snapshot(inBackpacks, backpacks, counted, unknown, outdated, linked, withNested, oldestAge);
    }

    private static List<ItemStack> parse(UUID uuid, Reply reply, RegistryAccess registries) {
        synchronized (PARSED) {
            List<ItemStack> cached = PARSED.get(uuid);
            if (cached != null) {
                return cached;
            }
            List<ItemStack> out = new ArrayList<>();
            if (reply.inventory() != null) {
                ListTag items = reply.inventory().getList("Items", Tag.TAG_COMPOUND);
                var ops = registries.createSerializationContext(NbtOps.INSTANCE);
                for (int i = 0; i < items.size(); i++) {
                    // Each entry is {Slot:int, ...stack}; the oversized codec keeps counts above 99.
                    CodecHelper.OVERSIZED_ITEM_STACK_CODEC.parse(ops, items.getCompound(i)).result()
                            .filter(s -> !s.isEmpty())
                            .ifPresent(out::add);
                }
            }
            PARSED.put(uuid, out);
            return out;
        }
    }

    // ---------------------------------------------------------------- requests

    private static void maybeRequest(UUID uuid, long now, long refreshMs, boolean dirty) {
        ClientPacketListener conn = Minecraft.getInstance().getConnection();
        if (conn == null || !((ICommonPacketListener) (Object) conn).hasChannel(RequestBackpackInventoryContentsPayload.TYPE)) {
            return; // server doesn't have Sophisticated Backpacks' channel: send nothing
        }
        Long lastForThis = LAST_REQUEST_MS.get(uuid);
        long gap = dirty ? MIN_GAP_DIRTY_REQUEST_MS : refreshMs;
        if (lastForThis != null && now - lastForThis < gap) {
            return;
        }
        if (now - windowStartMs >= 1000) {
            windowStartMs = now;
            requestsInWindow = 0;
        }
        if (requestsInWindow >= MAX_REQUESTS_PER_SECOND) {
            return; // budget used up; the next count will ask again
        }
        requestsInWindow++;
        LAST_REQUEST_MS.put(uuid, now);
        PacketDistributor.sendToServer(new RequestBackpackInventoryContentsPayload(uuid));
    }
}
/*
⠀  ⠀⣠⠶⠾⠟⠃⠀⠀⠀⠀⠀⠀⠈⠙⠳⣆
    ⣤ ⠁⠀⠀⠀⠀⠀⠀⠀⠀⠀ ⢠ ⣶⣶
⠘⠁ ⢶⢾⣯⣍⡁⠀⠀⠀⠀  ⢰ ⣨⣿⢸⠄
⣠⢾ ⣾⣿⣿⣷⠀⠀⠀⠀     ⢠ ⣿⡿⡎
⠃⢹ ⢿⣿⡟⣹⠀⠀⠀     ⠀⠘ ⣉⣑⠁
  ⠀⠙ ⣤⠔⠋

*/
