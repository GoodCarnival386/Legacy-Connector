package legacyconnector.v1_12_2.net.minecraft.client.model;

import com.google.common.collect.Lists;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.kylebeep.legacyconnector.client.LegacyArmorPose;
import org.kylebeep.legacyconnector.v1_7_10.client.DisplayLists;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;

/**
 * 1.12.2 model part. Rendering applies the legacy transform (offset, rotation point, Z-Y-X rotation) to the render context's matrix
 * stack and emits the boxes as modern cubes into an entity buffer for the bound texture, with the current colour and lightmap
 * coordinates. Inside a display list being compiled the draw is recorded and replayed with each call of the list.
 */
public class ModelRenderer implements LegacyArmorPose.Part {
    public float textureWidth;
    public float textureHeight;
    private int textureOffsetX;
    private int textureOffsetY;
    public float rotationPointX;
    public float rotationPointY;
    public float rotationPointZ;
    public float rotateAngleX;
    public float rotateAngleY;
    public float rotateAngleZ;
    private boolean compiled;
    private int displayList;
    /** The scale of the first render call: 1.12.2 baked the boxes into the display list at that scale and reused it for every later call. */
    private float compiledScale = 0.0625F;
    public boolean mirror;
    public boolean showModel = true;
    public boolean isHidden;
    public List<ModelBox> cubeList = Lists.newArrayList();
    public List<ModelRenderer> childModels;
    public final String boxName;
    private final ModelBase baseModel;
    public float offsetX;
    public float offsetY;
    public float offsetZ;
    private final org.kylebeep.legacyconnector.v1_7_10.client.PartLayers mcc$layers = new org.kylebeep.legacyconnector.v1_7_10.client.PartLayers(this::mcc$boxes);

    public ModelRenderer(ModelBase model, String boxNameIn) {
        textureWidth = 64.0F;
        textureHeight = 32.0F;
        baseModel = model;
        model.boxList.add(this);
        boxName = boxNameIn;
        setTextureSize(model.textureWidth, model.textureHeight);
    }

    public ModelRenderer(ModelBase model) {
        this(model, null);
    }

    public ModelRenderer(ModelBase model, int texOffX, int texOffY) {
        this(model);
        setTextureOffset(texOffX, texOffY);
    }

    public void addChild(ModelRenderer renderer) {
        if (childModels == null) childModels = Lists.newArrayList();
        childModels.add(renderer);
    }

    public ModelRenderer setTextureOffset(int x, int y) {
        textureOffsetX = x;
        textureOffsetY = y;
        return this;
    }

    public ModelRenderer addBox(String partName, float offX, float offY, float offZ, int width, int height, int depth) {
        partName = boxName + "." + partName;
        TextureOffset offset = baseModel.getTextureOffset(partName);
        if (offset != null) setTextureOffset(offset.textureOffsetX, offset.textureOffsetY);
        cubeList.add(new ModelBox(this, textureOffsetX, textureOffsetY, offX, offY, offZ, width, height, depth, 0.0F).setBoxName(partName));
        return this;
    }

    public ModelRenderer addBox(float offX, float offY, float offZ, int width, int height, int depth) {
        cubeList.add(new ModelBox(this, textureOffsetX, textureOffsetY, offX, offY, offZ, width, height, depth, 0.0F));
        return this;
    }

    public ModelRenderer addBox(float offX, float offY, float offZ, int width, int height, int depth, boolean mirrored) {
        cubeList.add(new ModelBox(this, textureOffsetX, textureOffsetY, offX, offY, offZ, width, height, depth, 0.0F, mirrored));
        return this;
    }

    public void addBox(float offX, float offY, float offZ, int width, int height, int depth, float scaleFactor) {
        cubeList.add(new ModelBox(this, textureOffsetX, textureOffsetY, offX, offY, offZ, width, height, depth, scaleFactor));
    }

    public void setRotationPoint(float rotationPointXIn, float rotationPointYIn, float rotationPointZIn) {
        rotationPointX = rotationPointXIn;
        rotationPointY = rotationPointYIn;
        rotationPointZ = rotationPointZIn;
    }

    public void render(float scale) {
        // coremod hook site (no-op unless listed): first thing, as 1.12 (and in renderWithRotation); not while a
        // display list records the call, which calls render again when it is played
        if (org.kylebeep.legacyconnector.v1_12_2.client.CoremodSitesRender1122b.MODEL_PART.listed() && !DisplayLists.recording()) org.kylebeep.legacyconnector.v1_12_2.client.CoremodSitesRender1122b.fire(org.kylebeep.legacyconnector.v1_12_2.client.CoremodSitesRender1122b.MODEL_PART, this);
        if (isHidden || !showModel) return;
        if (DisplayLists.recording() && DisplayLists.record(() -> render(scale))) return;
        mcc$compile(scale);
        PoseStack pose = RenderContext.pose();
        if (pose == null) return;
        pose.pushPose();
        try {
            pose.translate(offsetX, offsetY, offsetZ);
            transform(pose, scale);
            draw(pose, compiledScale);
            if (childModels != null) for (ModelRenderer child : childModels) child.render(scale);
        } finally {
            pose.popPose();
        }
    }

    /**
     * The boxes become a display list, at the scale of the first call for good. The part draws its boxes itself here; its list is only filled for those who
     * call it: a kind of part of a mod's own, or a mod that asks for it (Forge mods reach this method and the two fields by reflection).
     */
    private void compileDisplayList(float scale) {
        compiledScale = scale;
        // the list goes on for good: a mod that makes its model anew for every frame must not keep them all through it
        var self = new java.lang.ref.WeakReference<>(this);
        displayList = DisplayLists.part(() -> {
            PoseStack pose = RenderContext.pose();
            ModelRenderer part = self.get();
            if (pose != null && part != null) part.draw(pose, scale);
        });
        compiled = true;
    }

    private void mcc$compile(float scale) {
        if (compiled) return;
        if (getClass() != ModelRenderer.class) {
            compileDisplayList(scale);
            return;
        }
        compiledScale = scale;
        displayList = DisplayLists.generate(1);
        compiled = true;
    }

    /** The part alone, turned about Y, X and Z in this order; its offset and children are left out (the wolf's head and tail). */
    public void renderWithRotation(float scale) {
        if (org.kylebeep.legacyconnector.v1_12_2.client.CoremodSitesRender1122b.MODEL_PART.listed() && !DisplayLists.recording()) org.kylebeep.legacyconnector.v1_12_2.client.CoremodSitesRender1122b.fire(org.kylebeep.legacyconnector.v1_12_2.client.CoremodSitesRender1122b.MODEL_PART, this);
        if (isHidden || !showModel) return;
        if (DisplayLists.recording() && DisplayLists.record(() -> renderWithRotation(scale))) return;
        mcc$compile(scale);
        PoseStack pose = RenderContext.pose();
        if (pose == null) return;
        pose.pushPose();
        try {
            if (!mcc$armorPose(pose, scale)) {
                pose.translate(rotationPointX * scale, rotationPointY * scale, rotationPointZ * scale);
                pose.mulPose(new Quaternionf().rotationYXZ(rotateAngleY, rotateAngleX, rotateAngleZ));
            }
            draw(pose, compiledScale);
        } finally {
            pose.popPose();
        }
    }

    /** Applies this part's transform to the matrix stack without drawing (attaching other renders to a part). */
    public void postRender(float scale) {
        if (isHidden || !showModel) return;
        if (DisplayLists.recording() && DisplayLists.record(() -> postRender(scale))) return;
        mcc$compile(scale);
        PoseStack pose = RenderContext.pose();
        if (pose != null) transform(pose, scale);
    }

    @Override
    public float mcc$reach(Vector3f direction, float scale) {
        float reach = Float.NEGATIVE_INFINITY;
        for (ModelBox box : cubeList) {
            reach = Math.max(reach, LegacyArmorPose.boxReach(direction, box.posX1, box.posY1, box.posZ1, box.posX2, box.posY2, box.posZ2));
        }
        if (childModels != null) for (ModelRenderer child : childModels) {
            if (child.showModel && !child.isHidden) reach = Math.max(reach, LegacyArmorPose.childReach(child, direction, scale,
                    child.rotationPointX, child.rotationPointY, child.rotationPointZ, child.offsetX, child.offsetY, child.offsetZ,
                    child.rotateAngleX, child.rotateAngleY, child.rotateAngleZ));
        }
        return reach;
    }

    /** A legacy armor part takes the pose of the wearer's modern model (LegacyArmorPose). */
    private boolean mcc$armorPose(PoseStack pose, float scale) {
        return org.kylebeep.legacyconnector.client.LegacyArmorPose.transform(this, pose, scale, rotationPointX,
                org.kylebeep.legacyconnector.client.LegacyArmorPose.atOrigin(rotationPointX, rotationPointY, rotationPointZ, rotateAngleX, rotateAngleY, rotateAngleZ));
    }

    private void transform(PoseStack pose, float scale) {
        if (mcc$armorPose(pose, scale)) return;
        pose.translate(rotationPointX * scale, rotationPointY * scale, rotationPointZ * scale);
        if (rotateAngleX != 0 || rotateAngleY != 0 || rotateAngleZ != 0) pose.mulPose(new Quaternionf().rotationZYX(rotateAngleZ, rotateAngleY, rotateAngleX));
    }

    private void mcc$boxes(org.kylebeep.legacyconnector.v1_7_10.client.PartLayers.Boxes to) {
        for (ModelBox b : cubeList) to.box(b.posX1, b.posY1, b.posZ1, b.posX2, b.posY2, b.posZ2, b.mcc$grow);
    }

    private void draw(PoseStack pose, float scale) {
        if (cubeList.isEmpty()) return;
        // modern cubes are emitted in 1/16 units; legacy code passes the unit scale explicitly (almost always 1/16)
        boolean rescale = Math.abs(scale - 0.0625F) > 1.0E-6F;
        if (rescale) {
            pose.pushPose();
            pose.scale(scale * 16.0F, scale * 16.0F, scale * 16.0F);
        }
        var buffer = RenderContext.modelBuffer(mcc$layers, pose.last());
        int light = RenderContext.vertexLight(), overlay = RenderContext.overlay(), color = RenderContext.argb();
        boolean ownDraw = false, apart = RenderContext.flatBoxesApart(), flat = false;
        for (ModelBox box : cubeList) {
            if (ModelBox.mcc$drawsItself(box)) ownDraw = true;
            else if (apart && box.mcc$flat) flat = true;
            else if (box.mcc$cube != null) box.mcc$cube.compile(pose.last(), buffer, light, overlay, color);
        }
        if (flat) { // after the others: it ends the buffer they were written to
            var flats = RenderContext.flatModelBuffer(mcc$layers, pose.last());
            for (ModelBox box : cubeList) {
                if (box.mcc$flat && box.mcc$cube != null && !ModelBox.mcc$drawsItself(box)) box.mcc$cube.compile(pose.last(), flats, light, overlay, color);
            }
        }
        if (rescale) pose.popPose();
        // a box that overrides render (a mod's extruded-texture or custom-shaped box) draws itself through the buffer, as 1.12's
        // compileDisplayList had every box do; its vertices carry the scale themselves
        if (ownDraw) {
            var legacyBuffer = legacyconnector.v1_12_2.net.minecraft.client.renderer.Tessellator.getInstance().getBuffer();
            for (ModelBox box : cubeList) {
                if (!ModelBox.mcc$drawsItself(box)) continue;
                try {
                    box.render(legacyBuffer, scale);
                } catch (RuntimeException | LinkageError e) {
                    legacyconnector.v1_12_2.net.minecraft.client.renderer.Tessellator.mcc$reset();
                    ModelBox.mcc$failed(box, e);
                }
            }
        }
    }

    public ModelRenderer setTextureSize(int textureWidthIn, int textureHeightIn) {
        textureWidth = textureWidthIn;
        textureHeight = textureHeightIn;
        return this;
    }
}
