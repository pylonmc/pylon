package io.github.pylonmc.pylon.api;

import io.github.pylonmc.rebar.item.ItemTypeWrapper;
import java.util.*;
import kotlin.Pair;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.bukkit.Location;
import org.bukkit.World;
import org.jetbrains.annotations.NotNull;

@Getter
@RequiredArgsConstructor(access = AccessLevel.PRIVATE)
public final class RadioChannel {

    private final @NotNull World world;
    private final @NotNull Id id;

    private final Set<Emitter> emitters = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<Receiver> receivers = Collections.newSetFromMap(new IdentityHashMap<>());

    public void registerReceiver(@NotNull Receiver receiver) {
        if (receivers.add(receiver)) {
            notifyChannelUpdated();
        }
    }

    public void unregisterReceiver(@NotNull Receiver receiver) {
        if (receivers.remove(receiver)) {
            notifyChannelUpdated();
        }
    }

    public void emit(@NotNull Emitter emitter) {
        if (emitters.add(emitter)) {
            notifyChannelUpdated();
        }
    }

    public void stopEmitting(@NotNull Emitter emitter) {
        if (emitters.remove(emitter)) {
            notifyChannelUpdated();
        }
    }

    public void notifyChannelUpdated() {
        for (Receiver receiver : receivers) {
            receiver.notifyChannelUpdated();
        }
    }

    public Set<Emitter> getEmitters() {
        return Collections.unmodifiableSet(emitters);
    }

    public Set<Receiver> getReceivers() {
        return Collections.unmodifiableSet(receivers);
    }

    public interface Receiver {
        @NotNull Location getLocation();
        void notifyChannelUpdated();
    }

    public interface Emitter {
        @NotNull Location getLocation();
        double getStrength();
    }

    public record Id(@NotNull ItemTypeWrapper item1, @NotNull ItemTypeWrapper item2, @NotNull ItemTypeWrapper item3) {
    }

    public static RadioChannel.Id DEFAULT_ID = new Id(ItemTypeWrapper.AIR, ItemTypeWrapper.AIR, ItemTypeWrapper.AIR);

    private static final Map<Pair<UUID, Id>, RadioChannel> CHANNELS = new HashMap<>();

    public static @NotNull RadioChannel getChannel(@NotNull World world, @NotNull Id id) {
        return CHANNELS.computeIfAbsent(new Pair<>(world.getUID(), id), _ -> new RadioChannel(world, id));
    }
}
