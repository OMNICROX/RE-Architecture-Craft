package gtnharch.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import gtnharch.Detail;
import gtnharch.ShapeBE;
import gtnharch.ShapeData;
import gtnharch.ShapeItem;
import gtnharch.ShapeItems;
import gtnharch.geom.Geometry;
import gtnharch.geom.Mesh;
import gtnharch.geom.Placement;
import gtnharch.geom.V3;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;

public final class PlacementPreview {
   /**
    * The ghost is drawn like a translucent entity (block atlas, world light). As translucent terrain at full brightness,
    * which it was until 1.5.6, shader packs drew it as a solid glowing block.
    */
   private static RenderType ghost() {
      return net.minecraft.client.renderer.Sheets.translucentBlockItemSheet();
   }

   static int light(net.minecraft.world.level.Level level, BlockPos pos) {
      return net.minecraft.util.LightCoordsUtil.pack(
         level.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, pos), level.getBrightness(net.minecraft.world.level.LightLayer.SKY, pos)
      );
   }

   /** submits the ghost; pose is the level's camera-relative pose */
   public static void render(PoseStack pose, net.minecraft.client.renderer.SubmitNodeCollector collector) {
      gtnharch.LodMaterials.pruneClient(Minecraft.getInstance().level);
      net.minecraft.client.Camera camera = Minecraft.getInstance().gameRenderer.getMainCamera();
      {
         Minecraft var1 = Minecraft.getInstance();
         if (var1.player != null && var1.level != null && var1.hitResult instanceof BlockHitResult var2 && var2.getType() == Type.BLOCK) {
            ItemStack var34 = var1.player.getMainHandItem();
            if (var34.getItem() instanceof ShapeItem) {
               try {
                  int var4 = Detail.codeOf(var34);
                  if (var4 >= 0) {
                     detail(pose, collector, camera, var1, var2, var34, var4);
                     return;
                  }

                  BlockPos var5 = var2.getBlockPos();
                  BlockPos var6 = Detail.givesWay(var1.level.getBlockState(var5)) ? var5 : var5.relative(var2.getDirection());
                  if (!Detail.givesWay(var1.level.getBlockState(var6))) {
                     return;
                  }

                  Vec3 var7 = var2.getLocation();
                  V3 var8 = new V3(
                     var7.x - (double)var6.getX() - 0.5,
                     var7.y - (double)var6.getY() - 0.5,
                     var7.z - (double)var6.getZ() - 0.5
                  );
                  BlockPos var9 = var6.relative(var2.getDirection().getOpposite());
                  ShapeData var10 = var1.level.getBlockEntity(var9) instanceof ShapeBE var11 ? var11.data() : null;
                  int var35 = ShapeItems.shapeOf(var34);
                  Placement.Result var36 = ShapeItem.orient(var35, var2.getDirection().get3DDataValue(), var8, var1.player.isShiftKeyDown(), var10);
                  Mesh var13 = Geometry.mesh(new Geometry.Key(var35, var36.side(), var36.turn(), var36.offX(), 0, ShapeItems.extraOf(var34)));
                  BlockState var14 = ShapeItems.baseOf(var34);
                  TextureAtlasSprite var15 = ShapeModels.mat(var14).sprite();
                  int tint = ShapeModels.tint(var14, var1.level, var6);
                  Vec3 var16 = camera.position();
                  PoseStack var17 = pose;
                  var17.pushPose();
                  var17.translate(
                     (double)var6.getX() - var16.x, (double)var6.getY() - var16.y, (double)var6.getZ() - var16.z
                  );
                  int light = light(var1.level, var6);
                  collector.submitCustomGeometry(var17, ghost(), (var18, var20) -> {

                  for (Mesh.Face var22 : var13.faces) {
                     int var23 = var22.count();
                     int[][] var24 = var23 == 4 ? new int[][]{{0, 1, 2, 3}} : new int[var23 - 2][];
                     if (var23 != 4) {
                        for (int var25 = 1; var25 + 1 < var23; var25++) {
                           var24[var25 - 1] = new int[]{0, var25, var25 + 1, var25 + 1};
                        }
                     }

                     for (int[] var28 : var24) {
                        for (int var32 : var28) {
                           var20.addVertex(var18, (float)var22.pos[var32 * 3], (float)var22.pos[var32 * 3 + 1], (float)var22.pos[var32 * 3 + 2])
                              .setColor(tint >> 16 & 0xFF, tint >> 8 & 0xFF, tint & 0xFF, 128)
                              .setUv(var15.getU((float) var22.uv[var32 * 2]), var15.getV((float) var22.uv[var32 * 2 + 1]))
                              .setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
                              .setLight(light)
                              .setNormal(var18, (float)var22.nrm[var32 * 3], (float)var22.nrm[var32 * 3 + 1], (float)var22.nrm[var32 * 3 + 2]);
                        }
                     }
                  }

                  });
                  var17.popPose();
               } catch (RuntimeException var33) {
               }
            }
         }
      }
   }

   static void detail(PoseStack pose, net.minecraft.client.renderer.SubmitNodeCollector collector, net.minecraft.client.Camera camera, Minecraft var1, BlockHitResult var2, ItemStack var3, int var4) {
      BlockState var5 = ShapeItems.baseOf(var3);
      Detail.Preview var6 = Detail.preview(var1.level, var2.getLocation(), var2.getDirection(), var4, var5);
      if (var6 != null) {
         StringBuilder var7 = new StringBuilder();

         for (int var8 = 0; var8 < var6.boxes().length; var8++) {
            if (var8 > 0) {
               var7.append(',');
            }

            var7.append(var6.boxes()[var8]);
         }

         Mesh var32 = Geometry.mesh(new Geometry.Key(202, 0, 0, 0, 0, var7.toString()));
         TextureAtlasSprite var9 = ShapeModels.mat(var5).sprite();
         int tint = ShapeModels.tint(var5, var1.level, var6.pos());
         Vec3 var10 = camera.position();
         PoseStack var11 = pose;
         var11.pushPose();
         BlockPos var12 = var6.pos();
         var11.translate((double)var12.getX() - var10.x, (double)var12.getY() - var10.y, (double)var12.getZ() - var10.z);
         var11.translate(0.5, 0.5, 0.5);
         var11.scale(1.002F, 1.002F, 1.002F);
         var11.translate(-0.5, -0.5, -0.5);
         int light = light(var1.level, var12);
         int var16 = tint >> 16 & 0xFF;
         int var17 = (tint >> 8 & 0xFF) * (var6.ok() ? 255 : 80) / 255;
         int var18 = (tint & 0xFF) * (var6.ok() ? 255 : 80) / 255;
         int var19 = var6.ok() ? 140 : 120;
         collector.submitCustomGeometry(var11, ghost(), (var13, var15) -> {

         for (Mesh.Face var21 : var32.faces) {
            int var22 = var21.count();
            int[][] var23 = var22 == 4 ? new int[][]{{0, 1, 2, 3}} : new int[var22 - 2][];
            if (var22 != 4) {
               for (int var24 = 1; var24 + 1 < var22; var24++) {
                  var23[var24 - 1] = new int[]{0, var24, var24 + 1, var24 + 1};
               }
            }

            for (int[] var27 : var23) {
               for (int var31 : var27) {
                  var15.addVertex(var13, (float)var21.pos[var31 * 3], (float)var21.pos[var31 * 3 + 1], (float)var21.pos[var31 * 3 + 2])
                     .setColor(var16, var17, var18, var19)
                     .setUv(var9.getU((float) var21.uv[var31 * 2]), var9.getV((float) var21.uv[var31 * 2 + 1]))
                     .setOverlay(net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY)
                     .setLight(light)
                     .setNormal(var13, (float)var21.nrm[var31 * 3], (float)var21.nrm[var31 * 3 + 1], (float)var21.nrm[var31 * 3 + 2]);
               }
            }
         }

         });
         var11.popPose();
      }
   }
}
