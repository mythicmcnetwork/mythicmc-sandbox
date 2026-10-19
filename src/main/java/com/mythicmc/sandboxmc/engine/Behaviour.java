package com.mythicmc.sandboxmc.engine;

import java.util.ArrayList;
import java.util.List;

public final class Behaviour {

    public TriggerInstance trigger;
    public List<ConditionInstance> conditions = new ArrayList<>();
    public MatchMode match = MatchMode.ALL;
    public List<ActionInstance> onPass = new ArrayList<>();
    public List<ActionInstance> onFail = new ArrayList<>();
}
