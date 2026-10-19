package com.mythicmc.sandboxmc.build.support.cooldown.impl;

import com.mythicmc.sandboxmc.build.support.cooldown.AbstractCooldown;

import java.util.concurrent.TimeUnit;

public class TimeCooldown extends AbstractCooldown {
    public TimeCooldown(long amount, TimeUnit unit) {
        super(unit.toMillis(amount));
    }

    @Override
    protected long getNowTime() {
        return System.currentTimeMillis();
    }
}
