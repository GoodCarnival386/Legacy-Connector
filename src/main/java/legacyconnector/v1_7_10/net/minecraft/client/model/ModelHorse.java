package legacyconnector.v1_7_10.net.minecraft.client.model;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityHorse;
import legacyconnector.v1_7_10.net.minecraft.util.MathHelper;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;

/**
 * 1.7.10's horse model (also donkey, mule, zombie and skeleton horse; 128x128 texture). Boxes, pivots, the order of drawing and the pose are
 * those of the original class: a grown horse is drawn as it is, a foal in three parts of their own scale (legs, body with neck, head).
 */
public class ModelHorse extends ModelBase {
    private ModelRenderer head;
    private ModelRenderer mouthTop;
    private ModelRenderer mouthBottom;
    private ModelRenderer horseLeftEar;
    private ModelRenderer horseRightEar;
    private ModelRenderer muleLeftEar;
    private ModelRenderer muleRightEar;
    private ModelRenderer neck;
    private ModelRenderer horseFaceRopes;
    private ModelRenderer mane;
    private ModelRenderer body;
    private ModelRenderer tailBase;
    private ModelRenderer tailMiddle;
    private ModelRenderer tailTip;
    private ModelRenderer backLeftLeg;
    private ModelRenderer backLeftShin;
    private ModelRenderer backLeftHoof;
    private ModelRenderer backRightLeg;
    private ModelRenderer backRightShin;
    private ModelRenderer backRightHoof;
    private ModelRenderer frontLeftLeg;
    private ModelRenderer frontLeftShin;
    private ModelRenderer frontLeftHoof;
    private ModelRenderer frontRightLeg;
    private ModelRenderer frontRightShin;
    private ModelRenderer frontRightHoof;
    private ModelRenderer muleLeftChest;
    private ModelRenderer muleRightChest;
    private ModelRenderer horseSaddleBottom;
    private ModelRenderer horseSaddleFront;
    private ModelRenderer horseSaddleBack;
    private ModelRenderer horseLeftSaddleRope;
    private ModelRenderer horseLeftSaddleMetal;
    private ModelRenderer horseRightSaddleRope;
    private ModelRenderer horseRightSaddleMetal;
    private ModelRenderer horseLeftFaceMetal;
    private ModelRenderer horseRightFaceMetal;
    private ModelRenderer horseLeftRein;
    private ModelRenderer horseRightRein;

    public ModelHorse() {
        this.textureWidth = 128;
        this.textureHeight = 128;
        this.body = new ModelRenderer(this, 0, 34);
        this.body.addBox(-5.0F, -8.0F, -19.0F, 10, 10, 24);
        this.body.setRotationPoint(0.0F, 11.0F, 9.0F);
        this.tailBase = new ModelRenderer(this, 44, 0);
        this.tailBase.addBox(-1.0F, -1.0F, 0.0F, 2, 2, 3);
        this.tailBase.setRotationPoint(0.0F, 3.0F, 14.0F);
        setBoxRotation(this.tailBase, -1.134464F, 0.0F, 0.0F);
        this.tailMiddle = new ModelRenderer(this, 38, 7);
        this.tailMiddle.addBox(-1.5F, -2.0F, 3.0F, 3, 4, 7);
        this.tailMiddle.setRotationPoint(0.0F, 3.0F, 14.0F);
        setBoxRotation(this.tailMiddle, -1.134464F, 0.0F, 0.0F);
        this.tailTip = new ModelRenderer(this, 24, 3);
        this.tailTip.addBox(-1.5F, -4.5F, 9.0F, 3, 4, 7);
        this.tailTip.setRotationPoint(0.0F, 3.0F, 14.0F);
        setBoxRotation(this.tailTip, -1.40215F, 0.0F, 0.0F);
        this.backLeftLeg = new ModelRenderer(this, 78, 29);
        this.backLeftLeg.addBox(-2.5F, -2.0F, -2.5F, 4, 9, 5);
        this.backLeftLeg.setRotationPoint(4.0F, 9.0F, 11.0F);
        this.backLeftShin = new ModelRenderer(this, 78, 43);
        this.backLeftShin.addBox(-2.0F, 0.0F, -1.5F, 3, 5, 3);
        this.backLeftShin.setRotationPoint(4.0F, 16.0F, 11.0F);
        this.backLeftHoof = new ModelRenderer(this, 78, 51);
        this.backLeftHoof.addBox(-2.5F, 5.1F, -2.0F, 4, 3, 4);
        this.backLeftHoof.setRotationPoint(4.0F, 16.0F, 11.0F);
        this.backRightLeg = new ModelRenderer(this, 96, 29);
        this.backRightLeg.addBox(-1.5F, -2.0F, -2.5F, 4, 9, 5);
        this.backRightLeg.setRotationPoint(-4.0F, 9.0F, 11.0F);
        this.backRightShin = new ModelRenderer(this, 96, 43);
        this.backRightShin.addBox(-1.0F, 0.0F, -1.5F, 3, 5, 3);
        this.backRightShin.setRotationPoint(-4.0F, 16.0F, 11.0F);
        this.backRightHoof = new ModelRenderer(this, 96, 51);
        this.backRightHoof.addBox(-1.5F, 5.1F, -2.0F, 4, 3, 4);
        this.backRightHoof.setRotationPoint(-4.0F, 16.0F, 11.0F);
        this.frontLeftLeg = new ModelRenderer(this, 44, 29);
        this.frontLeftLeg.addBox(-1.9F, -1.0F, -2.1F, 3, 8, 4);
        this.frontLeftLeg.setRotationPoint(4.0F, 9.0F, -8.0F);
        this.frontLeftShin = new ModelRenderer(this, 44, 41);
        this.frontLeftShin.addBox(-1.9F, 0.0F, -1.6F, 3, 5, 3);
        this.frontLeftShin.setRotationPoint(4.0F, 16.0F, -8.0F);
        this.frontLeftHoof = new ModelRenderer(this, 44, 51);
        this.frontLeftHoof.addBox(-2.4F, 5.1F, -2.1F, 4, 3, 4);
        this.frontLeftHoof.setRotationPoint(4.0F, 16.0F, -8.0F);
        this.frontRightLeg = new ModelRenderer(this, 60, 29);
        this.frontRightLeg.addBox(-1.1F, -1.0F, -2.1F, 3, 8, 4);
        this.frontRightLeg.setRotationPoint(-4.0F, 9.0F, -8.0F);
        this.frontRightShin = new ModelRenderer(this, 60, 41);
        this.frontRightShin.addBox(-1.1F, 0.0F, -1.6F, 3, 5, 3);
        this.frontRightShin.setRotationPoint(-4.0F, 16.0F, -8.0F);
        this.frontRightHoof = new ModelRenderer(this, 60, 51);
        this.frontRightHoof.addBox(-1.6F, 5.1F, -2.1F, 4, 3, 4);
        this.frontRightHoof.setRotationPoint(-4.0F, 16.0F, -8.0F);
        this.head = new ModelRenderer(this, 0, 0);
        this.head.addBox(-2.5F, -10.0F, -1.5F, 5, 5, 7);
        this.head.setRotationPoint(0.0F, 4.0F, -10.0F);
        setBoxRotation(this.head, 0.5235988F, 0.0F, 0.0F);
        this.mouthTop = new ModelRenderer(this, 24, 18);
        this.mouthTop.addBox(-2.0F, -10.0F, -7.0F, 4, 3, 6);
        this.mouthTop.setRotationPoint(0.0F, 3.95F, -10.0F);
        setBoxRotation(this.mouthTop, 0.5235988F, 0.0F, 0.0F);
        this.mouthBottom = new ModelRenderer(this, 24, 27);
        this.mouthBottom.addBox(-2.0F, -7.0F, -6.5F, 4, 2, 5);
        this.mouthBottom.setRotationPoint(0.0F, 4.0F, -10.0F);
        setBoxRotation(this.mouthBottom, 0.5235988F, 0.0F, 0.0F);
        this.head.addChild(this.mouthTop);
        this.head.addChild(this.mouthBottom);
        this.horseLeftEar = new ModelRenderer(this, 0, 0);
        this.horseLeftEar.addBox(0.45F, -12.0F, 4.0F, 2, 3, 1);
        this.horseLeftEar.setRotationPoint(0.0F, 4.0F, -10.0F);
        setBoxRotation(this.horseLeftEar, 0.5235988F, 0.0F, 0.0F);
        this.horseRightEar = new ModelRenderer(this, 0, 0);
        this.horseRightEar.addBox(-2.45F, -12.0F, 4.0F, 2, 3, 1);
        this.horseRightEar.setRotationPoint(0.0F, 4.0F, -10.0F);
        setBoxRotation(this.horseRightEar, 0.5235988F, 0.0F, 0.0F);
        this.muleLeftEar = new ModelRenderer(this, 0, 12);
        this.muleLeftEar.addBox(-2.0F, -16.0F, 4.0F, 2, 7, 1);
        this.muleLeftEar.setRotationPoint(0.0F, 4.0F, -10.0F);
        setBoxRotation(this.muleLeftEar, 0.5235988F, 0.0F, 0.2617994F);
        this.muleRightEar = new ModelRenderer(this, 0, 12);
        this.muleRightEar.addBox(0.0F, -16.0F, 4.0F, 2, 7, 1);
        this.muleRightEar.setRotationPoint(0.0F, 4.0F, -10.0F);
        setBoxRotation(this.muleRightEar, 0.5235988F, 0.0F, -0.2617994F);
        this.neck = new ModelRenderer(this, 0, 12);
        this.neck.addBox(-2.05F, -9.8F, -2.0F, 4, 14, 8);
        this.neck.setRotationPoint(0.0F, 4.0F, -10.0F);
        setBoxRotation(this.neck, 0.5235988F, 0.0F, 0.0F);
        this.muleLeftChest = new ModelRenderer(this, 0, 34);
        this.muleLeftChest.addBox(-3.0F, 0.0F, 0.0F, 8, 8, 3);
        this.muleLeftChest.setRotationPoint(-7.5F, 3.0F, 10.0F);
        setBoxRotation(this.muleLeftChest, 0.0F, 1.570796F, 0.0F);
        this.muleRightChest = new ModelRenderer(this, 0, 47);
        this.muleRightChest.addBox(-3.0F, 0.0F, 0.0F, 8, 8, 3);
        this.muleRightChest.setRotationPoint(4.5F, 3.0F, 10.0F);
        setBoxRotation(this.muleRightChest, 0.0F, 1.570796F, 0.0F);
        this.horseSaddleBottom = new ModelRenderer(this, 80, 0);
        this.horseSaddleBottom.addBox(-5.0F, 0.0F, -3.0F, 10, 1, 8);
        this.horseSaddleBottom.setRotationPoint(0.0F, 2.0F, 2.0F);
        this.horseSaddleFront = new ModelRenderer(this, 106, 9);
        this.horseSaddleFront.addBox(-1.5F, -1.0F, -3.0F, 3, 1, 2);
        this.horseSaddleFront.setRotationPoint(0.0F, 2.0F, 2.0F);
        this.horseSaddleBack = new ModelRenderer(this, 80, 9);
        this.horseSaddleBack.addBox(-4.0F, -1.0F, 3.0F, 8, 1, 2);
        this.horseSaddleBack.setRotationPoint(0.0F, 2.0F, 2.0F);
        this.horseLeftSaddleMetal = new ModelRenderer(this, 74, 0);
        this.horseLeftSaddleMetal.addBox(-0.5F, 6.0F, -1.0F, 1, 2, 2);
        this.horseLeftSaddleMetal.setRotationPoint(5.0F, 3.0F, 2.0F);
        this.horseLeftSaddleRope = new ModelRenderer(this, 70, 0);
        this.horseLeftSaddleRope.addBox(-0.5F, 0.0F, -0.5F, 1, 6, 1);
        this.horseLeftSaddleRope.setRotationPoint(5.0F, 3.0F, 2.0F);
        this.horseRightSaddleMetal = new ModelRenderer(this, 74, 4);
        this.horseRightSaddleMetal.addBox(-0.5F, 6.0F, -1.0F, 1, 2, 2);
        this.horseRightSaddleMetal.setRotationPoint(-5.0F, 3.0F, 2.0F);
        this.horseRightSaddleRope = new ModelRenderer(this, 80, 0);
        this.horseRightSaddleRope.addBox(-0.5F, 0.0F, -0.5F, 1, 6, 1);
        this.horseRightSaddleRope.setRotationPoint(-5.0F, 3.0F, 2.0F);
        this.horseLeftFaceMetal = new ModelRenderer(this, 74, 13);
        this.horseLeftFaceMetal.addBox(1.5F, -8.0F, -4.0F, 1, 2, 2);
        this.horseLeftFaceMetal.setRotationPoint(0.0F, 4.0F, -10.0F);
        setBoxRotation(this.horseLeftFaceMetal, 0.5235988F, 0.0F, 0.0F);
        this.horseRightFaceMetal = new ModelRenderer(this, 74, 13);
        this.horseRightFaceMetal.addBox(-2.5F, -8.0F, -4.0F, 1, 2, 2);
        this.horseRightFaceMetal.setRotationPoint(0.0F, 4.0F, -10.0F);
        setBoxRotation(this.horseRightFaceMetal, 0.5235988F, 0.0F, 0.0F);
        this.horseLeftRein = new ModelRenderer(this, 44, 10);
        this.horseLeftRein.addBox(2.6F, -6.0F, -6.0F, 0, 3, 16);
        this.horseLeftRein.setRotationPoint(0.0F, 4.0F, -10.0F);
        this.horseRightRein = new ModelRenderer(this, 44, 5);
        this.horseRightRein.addBox(-2.6F, -6.0F, -6.0F, 0, 3, 16);
        this.horseRightRein.setRotationPoint(0.0F, 4.0F, -10.0F);
        this.mane = new ModelRenderer(this, 58, 0);
        this.mane.addBox(-1.0F, -11.5F, 5.0F, 2, 16, 4);
        this.mane.setRotationPoint(0.0F, 4.0F, -10.0F);
        setBoxRotation(this.mane, 0.5235988F, 0.0F, 0.0F);
        this.horseFaceRopes = new ModelRenderer(this, 80, 12);
        this.horseFaceRopes.addBox(-2.5F, -10.1F, -7.0F, 5, 5, 12, 0.2F);
        this.horseFaceRopes.setRotationPoint(0.0F, 4.0F, -10.0F);
        setBoxRotation(this.horseFaceRopes, 0.5235988F, 0.0F, 0.0F);
    }

    private static void setBoxRotation(ModelRenderer part, float x, float y, float z) {
        part.rotateAngleX = x;
        part.rotateAngleY = y;
        part.rotateAngleZ = z;
    }

    @Override
    public void render(Entity entity, float f, float f1, float f2, float f3, float f4, float f5) {
        EntityHorse horse = (EntityHorse) entity;
        int type = horse.getHorseType();
        float eating = horse.getGrassEatingAmount(0.0F);
        boolean adult = horse.isAdultHorse();
        boolean saddled = adult && horse.isHorseSaddled();
        boolean chested = adult && horse.isChested();
        boolean longEars = type == 1 || type == 2;
        float size = horse.getHorseSize();
        if (saddled) {
            this.horseFaceRopes.render(f5);
            this.horseSaddleBottom.render(f5);
            this.horseSaddleFront.render(f5);
            this.horseSaddleBack.render(f5);
            this.horseLeftSaddleRope.render(f5);
            this.horseLeftSaddleMetal.render(f5);
            this.horseRightSaddleRope.render(f5);
            this.horseRightSaddleMetal.render(f5);
            this.horseLeftFaceMetal.render(f5);
            this.horseRightFaceMetal.render(f5);
            if (Entity.mcc$get$riddenByEntity(horse) != null) {
                this.horseLeftRein.render(f5);
                this.horseRightRein.render(f5);
            }
        }
        if (!adult) {
            GL11.glPushMatrix();
            GL11.glScalef(size, 0.5F + size * 0.5F, size);
            GL11.glTranslatef(0.0F, 0.95F * (1.0F - size), 0.0F);
        }
        this.backLeftLeg.render(f5);
        this.backLeftShin.render(f5);
        this.backLeftHoof.render(f5);
        this.backRightLeg.render(f5);
        this.backRightShin.render(f5);
        this.backRightHoof.render(f5);
        this.frontLeftLeg.render(f5);
        this.frontLeftShin.render(f5);
        this.frontLeftHoof.render(f5);
        this.frontRightLeg.render(f5);
        this.frontRightShin.render(f5);
        this.frontRightHoof.render(f5);
        if (!adult) {
            GL11.glPopMatrix();
            GL11.glPushMatrix();
            GL11.glScalef(size, size, size);
            GL11.glTranslatef(0.0F, 1.35F * (1.0F - size), 0.0F);
        }
        this.body.render(f5);
        this.tailBase.render(f5);
        this.tailMiddle.render(f5);
        this.tailTip.render(f5);
        this.neck.render(f5);
        this.mane.render(f5);
        if (!adult) {
            GL11.glPopMatrix();
            GL11.glPushMatrix();
            float head = 0.5F + size * size * 0.5F;
            GL11.glScalef(head, head, head);
            if (eating <= 0.0F) {
                GL11.glTranslatef(0.0F, 1.35F * (1.0F - size), 0.0F);
            } else {
                GL11.glTranslatef(0.0F, 0.9F * (1.0F - size) * eating + 1.35F * (1.0F - size) * (1.0F - eating), 0.15F * (1.0F - size) * eating);
            }
        }
        if (longEars) {
            this.muleLeftEar.render(f5);
            this.muleRightEar.render(f5);
        } else {
            this.horseLeftEar.render(f5);
            this.horseRightEar.render(f5);
        }
        this.head.render(f5);
        if (!adult) GL11.glPopMatrix();
        if (chested) {
            this.muleLeftChest.render(f5);
            this.muleRightChest.render(f5);
        }
    }

    /** The angle between the last tick's and this tick's, the short way round. */
    private static float updateHorseRotation(float last, float now, float partialTicks) {
        float turn = now - last;
        while (turn < -180.0F) turn += 360.0F;
        while (turn >= 180.0F) turn -= 360.0F;
        return last + partialTicks * turn;
    }

    @Override
    public void setLivingAnimations(EntityLivingBase entity, float limbSwing, float limbSwingAmount, float partialTicks) {
        super.setLivingAnimations(entity, limbSwing, limbSwingAmount, partialTicks);
        float bodyYaw = updateHorseRotation(EntityLivingBase.mcc$get$prevRenderYawOffset(entity), EntityLivingBase.mcc$get$renderYawOffset(entity), partialTicks);
        float headYaw = updateHorseRotation(EntityLivingBase.mcc$get$prevRotationYawHead(entity), EntityLivingBase.mcc$get$rotationYawHead(entity), partialTicks);
        float lastPitch = Entity.mcc$get$prevRotationPitch(entity);
        float pitch = lastPitch + (Entity.mcc$get$rotationPitch(entity) - lastPitch) * partialTicks;
        float lookYaw = Math.max(-20.0F, Math.min(20.0F, headYaw - bodyYaw));
        float lookPitch = pitch / 57.29578F;
        if (limbSwingAmount > 0.2F) lookPitch += MathHelper.cos(limbSwing * 0.4F) * 0.15F * limbSwingAmount;
        EntityHorse horse = (EntityHorse) entity;
        float eating = horse.getGrassEatingAmount(partialTicks);
        float rearing = horse.getRearingAmount(partialTicks);
        float standing = 1.0F - rearing;
        float mouth = horse.func_110201_q(partialTicks);
        boolean waggingTail = horse.field_110278_bp != 0;
        boolean ridden = Entity.mcc$get$riddenByEntity(horse) != null;
        float age = Entity.mcc$get$ticksExisted(entity) + partialTicks;
        float swing = MathHelper.cos(limbSwing * 0.6662F + 3.141593F);
        float stride = swing * 0.8F * limbSwingAmount;
        this.head.rotationPointY = 4.0F;
        this.head.rotationPointZ = -10.0F;
        this.tailBase.rotationPointY = 3.0F;
        this.tailMiddle.rotationPointZ = 14.0F;
        this.muleRightChest.rotationPointY = 3.0F;
        this.muleRightChest.rotationPointZ = 10.0F;
        this.body.rotateAngleX = 0.0F;
        this.head.rotateAngleX = 0.5235988F + lookPitch;
        this.head.rotateAngleY = lookYaw / 57.29578F;
        this.head.rotateAngleX = ((rearing * (0.2617994F + lookPitch)) + (eating * 2.18166F)) + ((1.0F - Math.max(rearing, eating)) * this.head.rotateAngleX);
        this.head.rotateAngleY = (rearing * (lookYaw / 57.29578F)) + ((1.0F - Math.max(rearing, eating)) * this.head.rotateAngleY);
        this.head.rotationPointY = ((rearing * -6.0F) + (eating * 11.0F)) + ((1.0F - Math.max(rearing, eating)) * this.head.rotationPointY);
        this.head.rotationPointZ = ((rearing * -1.0F) + (eating * -10.0F)) + ((1.0F - Math.max(rearing, eating)) * this.head.rotationPointZ);
        this.tailBase.rotationPointY = (rearing * 9.0F) + (standing * this.tailBase.rotationPointY);
        this.tailMiddle.rotationPointZ = (rearing * 18.0F) + (standing * this.tailMiddle.rotationPointZ);
        this.muleRightChest.rotationPointY = (rearing * 5.5F) + (standing * this.muleRightChest.rotationPointY);
        this.muleRightChest.rotationPointZ = (rearing * 15.0F) + (standing * this.muleRightChest.rotationPointZ);
        this.body.rotateAngleX = (rearing * -0.7853981F) + (standing * this.body.rotateAngleX);
        this.horseLeftEar.rotationPointY = this.head.rotationPointY;
        this.horseRightEar.rotationPointY = this.head.rotationPointY;
        this.muleLeftEar.rotationPointY = this.head.rotationPointY;
        this.muleRightEar.rotationPointY = this.head.rotationPointY;
        this.neck.rotationPointY = this.head.rotationPointY;
        this.mouthTop.rotationPointY = 0.02F;
        this.mouthBottom.rotationPointY = 0.0F;
        this.mane.rotationPointY = this.head.rotationPointY;
        this.horseLeftEar.rotationPointZ = this.head.rotationPointZ;
        this.horseRightEar.rotationPointZ = this.head.rotationPointZ;
        this.muleLeftEar.rotationPointZ = this.head.rotationPointZ;
        this.muleRightEar.rotationPointZ = this.head.rotationPointZ;
        this.neck.rotationPointZ = this.head.rotationPointZ;
        this.mouthTop.rotationPointZ = 0.02F - (mouth * 1.0F);
        this.mouthBottom.rotationPointZ = 0.0F + (mouth * 1.0F);
        this.mane.rotationPointZ = this.head.rotationPointZ;
        this.horseLeftEar.rotateAngleX = this.head.rotateAngleX;
        this.horseRightEar.rotateAngleX = this.head.rotateAngleX;
        this.muleLeftEar.rotateAngleX = this.head.rotateAngleX;
        this.muleRightEar.rotateAngleX = this.head.rotateAngleX;
        this.neck.rotateAngleX = this.head.rotateAngleX;
        this.mouthTop.rotateAngleX = 0.0F - (0.09424778F * mouth);
        this.mouthBottom.rotateAngleX = 0.0F + (0.15707964F * mouth);
        this.mane.rotateAngleX = this.head.rotateAngleX;
        this.horseLeftEar.rotateAngleY = this.head.rotateAngleY;
        this.horseRightEar.rotateAngleY = this.head.rotateAngleY;
        this.muleLeftEar.rotateAngleY = this.head.rotateAngleY;
        this.muleRightEar.rotateAngleY = this.head.rotateAngleY;
        this.neck.rotateAngleY = this.head.rotateAngleY;
        this.mouthTop.rotateAngleY = 0.0F;
        this.mouthBottom.rotateAngleY = 0.0F;
        this.mane.rotateAngleY = this.head.rotateAngleY;
        this.muleLeftChest.rotateAngleX = stride / 5.0F;
        this.muleRightChest.rotateAngleX = -stride / 5.0F;
        float hindLift = 0.2617994F * rearing;
        float paw = MathHelper.cos(((age * 0.6F) + 3.141593F));
        this.frontLeftLeg.rotationPointY = (-2.0F * rearing) + (9.0F * standing);
        this.frontLeftLeg.rotationPointZ = (-2.0F * rearing) + (-8.0F * standing);
        this.frontRightLeg.rotationPointY = this.frontLeftLeg.rotationPointY;
        this.frontRightLeg.rotationPointZ = this.frontLeftLeg.rotationPointZ;
        this.backLeftShin.rotationPointY = this.backLeftLeg.rotationPointY + (MathHelper.sin(((1.5707964F + hindLift) + (standing * ((-swing * 0.5F) * limbSwingAmount)))) * 7.0F);
        this.backLeftShin.rotationPointZ = this.backLeftLeg.rotationPointZ + (MathHelper.cos(((4.712389F + hindLift) + (standing * ((-swing * 0.5F) * limbSwingAmount)))) * 7.0F);
        this.backRightShin.rotationPointY = this.backRightLeg.rotationPointY + (MathHelper.sin(((1.5707964F + hindLift) + (standing * ((swing * 0.5F) * limbSwingAmount)))) * 7.0F);
        this.backRightShin.rotationPointZ = this.backRightLeg.rotationPointZ + (MathHelper.cos(((4.712389F + hindLift) + (standing * ((swing * 0.5F) * limbSwingAmount)))) * 7.0F);
        float frontLeft = ((-1.0471976F + paw) * rearing) + (stride * standing);
        float frontRight = ((-1.0471976F + -paw) * rearing) + (-stride * standing);
        this.frontLeftShin.rotationPointY = this.frontLeftLeg.rotationPointY + (MathHelper.sin((1.5707964F + frontLeft)) * 7.0F);
        this.frontLeftShin.rotationPointZ = this.frontLeftLeg.rotationPointZ + (MathHelper.cos((4.712389F + frontLeft)) * 7.0F);
        this.frontRightShin.rotationPointY = this.frontRightLeg.rotationPointY + (MathHelper.sin((1.5707964F + frontRight)) * 7.0F);
        this.frontRightShin.rotationPointZ = this.frontRightLeg.rotationPointZ + (MathHelper.cos((4.712389F + frontRight)) * 7.0F);
        this.backLeftLeg.rotateAngleX = hindLift + (((-swing * 0.5F) * limbSwingAmount) * standing);
        this.backLeftShin.rotateAngleX = (-0.08726646F * rearing) + ((((-swing * 0.5F) * limbSwingAmount) - Math.max(0.0F, ((swing * 0.5F) * limbSwingAmount))) * standing);
        this.backLeftHoof.rotateAngleX = this.backLeftShin.rotateAngleX;
        this.backRightLeg.rotateAngleX = hindLift + (((swing * 0.5F) * limbSwingAmount) * standing);
        this.backRightShin.rotateAngleX = (-0.08726646F * rearing) + ((((swing * 0.5F) * limbSwingAmount) - Math.max(0.0F, ((-swing * 0.5F) * limbSwingAmount))) * standing);
        this.backRightHoof.rotateAngleX = this.backRightShin.rotateAngleX;
        this.frontLeftLeg.rotateAngleX = frontLeft;
        this.frontLeftShin.rotateAngleX = ((this.frontLeftLeg.rotateAngleX + (3.1415927F * Math.max(0.0F, (0.2F + (paw * 0.2F))))) * rearing) + ((stride + Math.max(0.0F, ((swing * 0.5F) * limbSwingAmount))) * standing);
        this.frontLeftHoof.rotateAngleX = this.frontLeftShin.rotateAngleX;
        this.frontRightLeg.rotateAngleX = frontRight;
        this.frontRightShin.rotateAngleX = ((this.frontRightLeg.rotateAngleX + (3.1415927F * Math.max(0.0F, (0.2F - (paw * 0.2F))))) * rearing) + ((-stride + Math.max(0.0F, ((-swing * 0.5F) * limbSwingAmount))) * standing);
        this.frontRightHoof.rotateAngleX = this.frontRightShin.rotateAngleX;
        this.backLeftHoof.rotationPointY = this.backLeftShin.rotationPointY;
        this.backLeftHoof.rotationPointZ = this.backLeftShin.rotationPointZ;
        this.backRightHoof.rotationPointY = this.backRightShin.rotationPointY;
        this.backRightHoof.rotationPointZ = this.backRightShin.rotationPointZ;
        this.frontLeftHoof.rotationPointY = this.frontLeftShin.rotationPointY;
        this.frontLeftHoof.rotationPointZ = this.frontLeftShin.rotationPointZ;
        this.frontRightHoof.rotationPointY = this.frontRightShin.rotationPointY;
        this.frontRightHoof.rotationPointZ = this.frontRightShin.rotationPointZ;
        if (horse.isHorseSaddled()) {
            this.horseSaddleBottom.rotationPointY = (rearing * 0.5F) + (standing * 2.0F);
            this.horseSaddleBottom.rotationPointZ = (rearing * 11.0F) + (standing * 2.0F);
            this.horseSaddleFront.rotationPointY = this.horseSaddleBottom.rotationPointY;
            this.horseSaddleBack.rotationPointY = this.horseSaddleBottom.rotationPointY;
            this.horseLeftSaddleRope.rotationPointY = this.horseSaddleBottom.rotationPointY;
            this.horseRightSaddleRope.rotationPointY = this.horseSaddleBottom.rotationPointY;
            this.horseLeftSaddleMetal.rotationPointY = this.horseSaddleBottom.rotationPointY;
            this.horseRightSaddleMetal.rotationPointY = this.horseSaddleBottom.rotationPointY;
            this.muleLeftChest.rotationPointY = this.muleRightChest.rotationPointY;
            this.horseSaddleFront.rotationPointZ = this.horseSaddleBottom.rotationPointZ;
            this.horseSaddleBack.rotationPointZ = this.horseSaddleBottom.rotationPointZ;
            this.horseLeftSaddleRope.rotationPointZ = this.horseSaddleBottom.rotationPointZ;
            this.horseRightSaddleRope.rotationPointZ = this.horseSaddleBottom.rotationPointZ;
            this.horseLeftSaddleMetal.rotationPointZ = this.horseSaddleBottom.rotationPointZ;
            this.horseRightSaddleMetal.rotationPointZ = this.horseSaddleBottom.rotationPointZ;
            this.muleLeftChest.rotationPointZ = this.muleRightChest.rotationPointZ;
            this.horseSaddleBottom.rotateAngleX = this.body.rotateAngleX;
            this.horseSaddleFront.rotateAngleX = this.body.rotateAngleX;
            this.horseSaddleBack.rotateAngleX = this.body.rotateAngleX;
            this.horseLeftRein.rotationPointY = this.head.rotationPointY;
            this.horseRightRein.rotationPointY = this.head.rotationPointY;
            this.horseFaceRopes.rotationPointY = this.head.rotationPointY;
            this.horseLeftFaceMetal.rotationPointY = this.head.rotationPointY;
            this.horseRightFaceMetal.rotationPointY = this.head.rotationPointY;
            this.horseLeftRein.rotationPointZ = this.head.rotationPointZ;
            this.horseRightRein.rotationPointZ = this.head.rotationPointZ;
            this.horseFaceRopes.rotationPointZ = this.head.rotationPointZ;
            this.horseLeftFaceMetal.rotationPointZ = this.head.rotationPointZ;
            this.horseRightFaceMetal.rotationPointZ = this.head.rotationPointZ;
            this.horseLeftRein.rotateAngleX = lookPitch;
            this.horseRightRein.rotateAngleX = lookPitch;
            this.horseFaceRopes.rotateAngleX = this.head.rotateAngleX;
            this.horseLeftFaceMetal.rotateAngleX = this.head.rotateAngleX;
            this.horseRightFaceMetal.rotateAngleX = this.head.rotateAngleX;
            this.horseFaceRopes.rotateAngleY = this.head.rotateAngleY;
            this.horseLeftFaceMetal.rotateAngleY = this.head.rotateAngleY;
            this.horseLeftRein.rotateAngleY = this.head.rotateAngleY;
            this.horseRightFaceMetal.rotateAngleY = this.head.rotateAngleY;
            this.horseRightRein.rotateAngleY = this.head.rotateAngleY;
            if (ridden) {
                this.horseLeftSaddleRope.rotateAngleX = -1.0471976F;
                this.horseLeftSaddleMetal.rotateAngleX = -1.0471976F;
                this.horseRightSaddleRope.rotateAngleX = -1.0471976F;
                this.horseRightSaddleMetal.rotateAngleX = -1.0471976F;
                this.horseLeftSaddleRope.rotateAngleZ = 0.0F;
                this.horseLeftSaddleMetal.rotateAngleZ = 0.0F;
                this.horseRightSaddleRope.rotateAngleZ = 0.0F;
                this.horseRightSaddleMetal.rotateAngleZ = 0.0F;
            } else {
                this.horseLeftSaddleRope.rotateAngleX = stride / 3.0F;
                this.horseLeftSaddleMetal.rotateAngleX = stride / 3.0F;
                this.horseRightSaddleRope.rotateAngleX = stride / 3.0F;
                this.horseRightSaddleMetal.rotateAngleX = stride / 3.0F;
                this.horseLeftSaddleRope.rotateAngleZ = stride / 5.0F;
                this.horseLeftSaddleMetal.rotateAngleZ = stride / 5.0F;
                this.horseRightSaddleRope.rotateAngleZ = -stride / 5.0F;
                this.horseRightSaddleMetal.rotateAngleZ = -stride / 5.0F;
            }
        }
        float tailLift = Math.min(0.0F, -1.3089F + limbSwingAmount * 1.5F);
        if (waggingTail) {
            this.tailBase.rotateAngleY = MathHelper.cos(age * 0.7F);
            tailLift = 0.0F;
        } else {
            this.tailBase.rotateAngleY = 0.0F;
        }
        this.tailMiddle.rotateAngleY = this.tailBase.rotateAngleY;
        this.tailTip.rotateAngleY = this.tailBase.rotateAngleY;
        this.tailMiddle.rotationPointY = this.tailBase.rotationPointY;
        this.tailTip.rotationPointY = this.tailBase.rotationPointY;
        this.tailMiddle.rotationPointZ = this.tailBase.rotationPointZ;
        this.tailTip.rotationPointZ = this.tailBase.rotationPointZ;
        this.tailBase.rotateAngleX = tailLift;
        this.tailMiddle.rotateAngleX = tailLift;
        this.tailTip.rotateAngleX = -0.2618F + tailLift;
    }
}
