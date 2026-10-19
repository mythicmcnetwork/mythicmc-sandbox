package com.mythicmc.sandboxmc.worldgen;

import com.mythicmc.sandboxmc.worldedit.Clipboard;

public final class Decoration {

    public final DecorationManifest manifest;
    public final Clipboard blocks;
    public final DecorationBundle bundle;

    public Decoration(DecorationManifest manifest, Clipboard blocks, DecorationBundle bundle) {
        this.manifest = manifest;
        this.blocks = blocks;
        this.bundle = bundle;
    }
}
