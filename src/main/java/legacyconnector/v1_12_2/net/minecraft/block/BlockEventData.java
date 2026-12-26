package legacyconnector.v1_12_2.net.minecraft.block;

import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;

/** A waiting block event (1.12.2 {@code BlockEventData}): the block at a position, an event id and a parameter. */
public class BlockEventData {
    private final BlockPos position;
    private final Block blockType;
    private final int eventID;
    private final int eventParameter;

    public BlockEventData(BlockPos pos, Block blockType, int eventId, int eventParameter) {
        this.position = pos;
        this.eventID = eventId;
        this.eventParameter = eventParameter;
        this.blockType = blockType;
    }

    public BlockPos getPosition() {
        return position;
    }

    public int getEventID() {
        return eventID;
    }

    public int getEventParameter() {
        return eventParameter;
    }

    public Block getBlock() {
        return blockType;
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof BlockEventData e && position.equals(e.position) && eventID == e.eventID && eventParameter == e.eventParameter
                && blockType == e.blockType;
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(position, eventID, eventParameter, blockType);
    }

    @Override
    public String toString() {
        return "TE(" + position + ")," + eventID + "," + eventParameter + "," + blockType;
    }
}
