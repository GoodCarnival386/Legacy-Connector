package legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler;

/** Handler priorities; as in Forge each is also a listener-list entry that marks the start of its phase. */
public enum EventPriority implements IEventListener {
    HIGHEST, HIGH, NORMAL, LOW, LOWEST;

    private static final EventPriority[] ALL = values();

    /** The priority the shared bus numbers from 4 (highest) to 0. */
    static EventPriority mcc$of(int priority) {
        return ALL[Math.max(0, Math.min(4, 4 - priority))];
    }

    @Override
    public void invoke(Event event) {
        event.setPhase(this);
    }
}
