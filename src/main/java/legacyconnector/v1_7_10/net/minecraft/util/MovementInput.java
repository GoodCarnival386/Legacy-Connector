package legacyconnector.v1_7_10.net.minecraft.util;

/** The local player's movement keys as 1.7.10 code reads them; refreshed from the modern input every client tick. */
public class MovementInput {
    public float moveStrafe;
    public float moveForward;
    public boolean jump;
    public boolean sneak;

    /** Reads the keys; nothing for an input without any ({@link MovementInputFromOptions} has them). */
    public void updatePlayerMoveState() {
    }

    /** Lets the game's input read its keys now, and takes over what it read; sneaking slows by the 0.3 of 1.7.10. */
    public void mcc$read(net.minecraft.client.player.Input in) {
        in.tick(false, 0.3F);
        if (in.shiftKeyDown) {
            in.leftImpulse *= 0.3F;
            in.forwardImpulse *= 0.3F;
        }
        moveStrafe = in.leftImpulse;
        moveForward = in.forwardImpulse;
        jump = in.jumping;
        sneak = in.shiftKeyDown;
    }
}
