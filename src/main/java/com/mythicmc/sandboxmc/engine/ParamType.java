package com.mythicmc.sandboxmc.engine;

public enum ParamType {
    STRING,     // a short line of text (anvil input)
    TEXT,       // a long message, colour codes allowed (chat input)
    EXPRESSION, // a math/logic expression evaluated at run time (see engine.expr)
    INT,
    DOUBLE,
    BOOLEAN,
    MATERIAL,
    ENUM,       // one of a fixed list of strings (enumValues)
    STAT_KEY,   // the name of an engine stat
    DIALOGUE,   // the id of a dialogue in this house
    FUNCTION,   // the name of a function in this house
    GUI,        // the id of a custom GUI in this house
    CINEMATIC,  // the name of a camera path in this house
    PARTICLE,   // a full particle effect, composed in / picked via the Particle Studio
    SOUND,      // a tune (saved, a starter, or composed on the fly), chosen via the Sound Studio
    ACTION_LIST,    // a nested action list, edited in place with the shared ActionListEditor
    CONDITION_LIST  // a nested condition list (+ its match mode), edited with the ConditionListEditor
}
