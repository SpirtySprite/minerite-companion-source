package kiru.swing.imports;

import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

/** Pure file parsing, safe to overlap with Minecraft bootstrap. Never touch game classes on this worker. */
public final class ImportSnapshots implements PreLaunchEntrypoint {
    private static volatile PickaxeImportReader.Snapshot ready;
    private static CompletableFuture<PickaxeImportReader.Snapshot> pending;

    @Override public void onPreLaunch() {
        refresh();
    }

    static Path folder() {
        return FabricLoader.getInstance().getGameDir().resolve("kiru/pickaxes");
    }

    /** F3+T and the studio explicitly rescan the library. Pack switches reuse the mounted snapshot. */
    public static synchronized CompletableFuture<PickaxeImportReader.Snapshot> refresh() {
        if (pending != null && !pending.isDone()) return pending;
        var path = folder();
        pending = CompletableFuture.supplyAsync(() -> PickaxeImportReader.read(path),
            task -> Thread.ofPlatform().daemon().name("Vector import reader").start(task))
            .thenApply(snapshot -> {
                ready = snapshot;
                return snapshot;
            });
        return pending;
    }

    static PickaxeImportReader.Snapshot current() {
        var snapshot = ready;
        return snapshot != null ? snapshot : refresh().join();
    }
}
