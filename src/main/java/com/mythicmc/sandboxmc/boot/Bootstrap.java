package com.mythicmc.sandboxmc.boot;


/**
 * Builds every subsystem onto a fresh Minestom server without binding a socket. Call order is the
 * contract: guards that must see an event first, rules that wrap already-registered rules, restores
 * before the saves that read them.
 */
public final class Bootstrap {

    private Bootstrap() {
    }

    public static LocalServer wire() {
        BootContext ctx = new BootContext();

        CoreModule.install(ctx);
        SessionModule.install(ctx);
        SocialModule.install(ctx);
        InteractionModule.install(ctx);
        BlockModule.install(ctx);
        // Paintings and item frames answer the same right-click as block rules and must lose to them.
        InteractionModule.installDecorations();
        InteractionModule.installBuildTools(ctx);
        EngineModule.install(ctx);
        // Shared worlds hang their resolvers off the engine services.
        WorldModule.install(ctx);
        // Houses and worlds must both be resolvable first.
        EngineModule.installRuntimes(ctx);
        CommandModule.install(ctx);
        PersistenceModule.install(ctx);

        return ctx.server;
    }
}
