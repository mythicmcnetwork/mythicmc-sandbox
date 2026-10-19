package com.mythicmc.sandboxmc.build.support.cooldown.impl;

import com.mythicmc.sandboxmc.build.support.GlobalMinestomTicker;
import com.mythicmc.sandboxmc.build.support.cooldown.AbstractCooldown;

public class TickCooldown extends AbstractCooldown {
    public TickCooldown(long ticks) {
        super(ticks);
    }

    @Override
    protected long getNowTime() {
        return GlobalMinestomTicker.getTick();
    }
}
