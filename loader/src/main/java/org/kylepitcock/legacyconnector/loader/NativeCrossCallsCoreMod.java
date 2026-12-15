package org.kylepitcock.legacyconnector.loader;

import cpw.mods.modlauncher.api.ITransformer;
import cpw.mods.modlauncher.api.ITransformerVotingContext;
import cpw.mods.modlauncher.api.TargetType;
import cpw.mods.modlauncher.api.TransformerVoteResult;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.neoforged.neoforgespi.coremod.ICoreMod;
import org.kylepitcock.legacyconnector.loader.transform.NativeCrossCalls;
import org.objectweb.asm.tree.ClassNode;

/**
 * FML Java coremod (a service of the loader jar, asked for its transformers after the mods are discovered): rewrites the classes of native 1.21.1
 * mods that call classes of hosted legacy jars, as {@link NativeCrossCalls#prepare} listed them. No transformer when there are none.
 */
public final class NativeCrossCallsCoreMod implements ICoreMod {
    @Override
    public Iterable<? extends ITransformer<?>> getTransformers() {
        Set<String> targets = NativeCrossCalls.targets();
        return targets.isEmpty() ? List.of() : List.of(new Rewrite(targets));
    }

    private record Rewrite(Set<String> names) implements ITransformer<ClassNode> {
        @Override
        public ClassNode transform(ClassNode input, ITransformerVotingContext context) {
            NativeCrossCalls.rewrite(input);
            return input;
        }

        @Override
        public TransformerVoteResult castVote(ITransformerVotingContext context) {
            return TransformerVoteResult.YES;
        }

        @Override
        public Set<Target<ClassNode>> targets() {
            return names.stream().map(Target::targetClass).collect(Collectors.toSet());
        }

        @Override
        public TargetType<ClassNode> getTargetType() {
            return TargetType.CLASS;
        }

        @Override
        public String[] labels() {
            return new String[] {"legacyconnector", "native_cross_calls"};
        }
    }
}
