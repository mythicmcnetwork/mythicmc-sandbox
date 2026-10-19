package com.mythicmc.sandboxmc.house.storage;

import module java.base;

/** Offline storage maintenance. Never run against a live house directory. */
public final class WorldStorageTool {
    public static void main(String[] args) throws Exception {
        if (args.length == 2 && args[0].equals("import")) {
            Path directory = Path.of(args[1]);
            if (!Files.isRegularFile(directory.resolve("world.polar")))
                throw new IllegalArgumentException("Import requires an existing world.polar");
            IndexedHouseLoader.open(directory);
            System.out.println("Indexed world ready; original world.polar retained. No server started.");
        } else if (args.length == 3 && args[0].equals("compact")) {
            new IndexedWorldFile(Path.of(args[1])).compactTo(Path.of(args[2]));
            System.out.println("Compacted copy written; source retained. Replace only while the plot is offline.");
        } else {
            throw new IllegalArgumentException("Usage: import <house-directory> | compact <source.myworld> <new.myworld>");
        }
    }
}
