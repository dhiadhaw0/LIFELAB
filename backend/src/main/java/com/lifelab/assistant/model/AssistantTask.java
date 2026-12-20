package com.lifelab.assistant.model;

/**
 * What the assistant can be asked to do. The instruction for each task is fixed here, on the server: a person supplies
 * material, never instructions.
 */
public enum AssistantTask {

    IMPROVE_WRITING("Give three specific, kind suggestions to improve this passage while keeping the author's own voice. "
            + "Do not rewrite the whole text."),
    EXPAND_IDEA("Suggest three different directions this idea could take, each in one or two sentences, "
            + "then one small first step that takes under ten minutes."),
    REFLECTION_PROMPTS("Offer four open, non-judgemental reflection questions inspired by this passage. Give no advice and "
            + "make no diagnosis. If the passage suggests the person is in distress, say gently that talking to someone they "
            + "trust, or to a professional, can help."),
    CHALLENGE_IDEAS("Suggest three small creative challenges of 3 to 7 days inspired by this material. For each, give a title "
            + "and one sentence on what to do each day.");

    private final String instruction;

    AssistantTask(String instruction) {
        this.instruction = instruction;
    }

    public String instruction() {
        return instruction;
    }
}
