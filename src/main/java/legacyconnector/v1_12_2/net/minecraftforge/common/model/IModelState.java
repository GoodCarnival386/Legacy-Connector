package legacyconnector.v1_12_2.net.minecraftforge.common.model;

import java.util.Optional;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.Models18;

/** The transform a model is baked with, per part (empty part: the whole model). */
public interface IModelState {
    default Optional<TRSRTransformation> apply(Optional<? extends IModelPart> part) {
        return Models18.apply(this, part);
    }

    /** Until 1.11.2 with Guava's Optional. */
    default com.google.common.base.Optional<TRSRTransformation> apply(com.google.common.base.Optional<? extends IModelPart> part) {
        return Models18.applyGuava(this, part);
    }
}
