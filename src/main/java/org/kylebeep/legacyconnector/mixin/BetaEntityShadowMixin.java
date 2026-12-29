package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.kylebeep.legacyconnector.vb1_7_3.client.ShadowOffsetB173;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(EntityRenderDispatcher.class)
public abstract class BetaEntityShadowMixin {
    @WrapOperation(method="render",at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;renderShadow(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/world/entity/Entity;FFLnet/minecraft/world/level/LevelReader;F)V"))
    private void legacyconnector$betaShadow(PoseStack pose,MultiBufferSource buffers,Entity entity,float weight,float partial,LevelReader level,float radius,Operation<Void> original){
        Runnable draw=()->original.call(pose,buffers,entity,weight,partial,level,radius);
        // 1.7.10 (and 1.6.4-1.4.7) entities: their shadow is measured from posY + getShadowSize(), as Render.renderShadow did
        if(org.kylebeep.legacyconnector.v1_7_10.client.ShadowOffset1710.hosts(entity)){org.kylebeep.legacyconnector.v1_7_10.client.ShadowOffset1710.render(entity,pose,draw);return;}
        if(org.kylebeep.legacyconnector.v1_7_10.bridge.CoremodSites.SHADOW_SIZE.listed()){double shift=org.kylebeep.legacyconnector.v1_7_10.bridge.CoremodSites.shadowShift(entity);if(shift!=0.0D){org.kylebeep.legacyconnector.v1_7_10.client.ShadowOffset1710.renderShifted(shift,pose,()->ShadowOffsetB173.render(entity,pose,draw));return;}}
        ShadowOffsetB173.render(entity,pose,draw);
    }
    @ModifyExpressionValue(method="renderShadow",at=@At(value="INVOKE",target="Lnet/minecraft/util/Mth;lerp(DDD)D",ordinal=1))
    private static double legacyconnector$betaShadowSource(double y){return org.kylebeep.legacyconnector.v1_7_10.client.ShadowOffset1710.sourceY(ShadowOffsetB173.sourceY(y));}
    // The strength handed on here is faded by the height over the block already. Sodium's own drawing of the block fades it by that height once more, which
    // leaves nothing of a shadow measured from half a creature's height: it is given no height to fade by, and the pose holds the difference.
    @WrapOperation(method="renderShadow",at=@At(value="INVOKE",target="Lnet/minecraft/client/renderer/entity/EntityRenderDispatcher;renderBlockShadow(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lcom/mojang/blaze3d/vertex/VertexConsumer;Lnet/minecraft/world/level/chunk/ChunkAccess;Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;DDDFF)V"))
    private static void legacyconnector$shadowFadedOnce(PoseStack.Pose pose,VertexConsumer buffer,ChunkAccess chunk,LevelReader level,BlockPos pos,double x,double y,double z,float radius,float strength,Operation<Void> original){
        double above=y-pos.getY();
        if(above==0.0D||org.kylebeep.legacyconnector.v1_7_10.client.ShadowOffset1710.sourceY(ShadowOffsetB173.sourceY(0.0D))==0.0D)original.call(pose,buffer,chunk,level,pos,x,y,z,radius,strength);
        else original.call(org.kylebeep.legacyconnector.v1_7_10.client.ShadowOffset1710.fromBlock(pose,above),buffer,chunk,level,pos,x,(double)pos.getY(),z,radius,strength);
    }
}
