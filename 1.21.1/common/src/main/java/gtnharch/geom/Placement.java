package gtnharch.geom;

import java.util.HashMap;
import java.util.Map;

public final class Placement {
   private static final Map<String, String> OPP = new HashMap<>();
   private static final int D = 0;
   private static final int U = 1;
   private static final int N = 2;
   private static final int S = 3;
   private static final int W = 4;
   private static final int E = 5;

   static String[] generic(String var0) {
      return switch (var0) {
         case "lrStraight" -> new String[]{null, null, null, null, "G:RightEnd", "G:LeftEnd"};
         case "lrCorner" -> new String[]{null, null, null, "G:LeftEnd", "G:RightEnd", null};
         case "rlCorner" -> new String[]{null, null, "G:RightEnd", null, null, "G:LeftEnd"};
         case "tbOffset" -> new String[]{"G:OffsetBottom", "G:OffsetTop", null, null, null, null};
         default -> null;
      };
   }

   public static String profileLocal(int var0, int var1) {
      int var2 = ShapeTable.kind(var0);
      if (var2 == 1) {
         switch (var0) {
            case 0:
            case 7:
               if (var1 == 5) {
                  return "R:Left";
               }

               if (var1 == 4) {
                  return "R:Right";
               }
               break;
            case 1:
            case 8:
               if (var1 == 3) {
                  return "R:Left";
               }

               if (var1 == 4) {
                  return "R:Right";
               }
               break;
            case 2:
            case 9:
               if (var1 == 5) {
                  return "R:Left";
               }

               if (var1 == 2) {
                  return "R:Right";
               }
               break;
            case 3:
            case 4:
            case 44:
               return "R:Ridge";
            case 5:
            case 6:
            case 45:
               return "R:Valley";
            case 10:
            case 11:
            case 12:
            case 13:
            case 14:
            case 15:
            case 16:
            case 17:
            case 18:
            case 19:
            case 20:
            case 21:
            case 22:
            case 23:
            case 24:
            case 25:
            case 26:
            case 27:
            case 28:
            case 29:
            case 30:
            case 31:
            case 32:
            case 33:
            case 34:
            case 35:
            case 36:
            case 37:
            case 38:
            case 39:
            case 40:
            case 41:
            case 42:
            case 43:
         }

         return "R:None";
      } else if (var2 == 2) {
         String[] var3 = generic(ShapeTable.PROFILE[var0]);
         return var3 == null ? null : var3[var1];
      } else {
         return null;
      }
   }

   static int dirIndex(V3 var0) {
      return var0.facing();
   }

   static V3 dirVec(int var0) {
      return switch (var0) {
         case 0 -> new V3(0.0, -1.0, 0.0);
         case 1 -> new V3(0.0, 1.0, 0.0);
         case 2 -> new V3(0.0, 0.0, -1.0);
         case 3 -> new V3(0.0, 0.0, 1.0);
         case 4 -> new V3(-1.0, 0.0, 0.0);
         default -> new V3(1.0, 0.0, 0.0);
      };
   }

   public static String profileGlobal(int var0, int var1, int var2, int var3) {
      M3 var4 = M3.SIDE_TURN[Math.floorMod(var1, 6)][Math.floorMod(var2, 4)];
      V3 var5 = dirVec(var3);
      int var6 = var4.imul(var5.x, var5.y, var5.z).facing();
      return profileLocal(var0, var6);
   }

   static boolean matches(String var0, String var1) {
      String var2 = OPP.get(var0);
      if (var2 != null) {
         return var2.equals(var1);
      } else {
         return var0 == null ? var1 == null : var0.equals(var1);
      }
   }

   public static Placement.Result orient(int var0, int var1, V3 var2, boolean var3, int var4, int var5, int var6, int var7) {
      boolean var8 = var0 == 70 || var0 == 71 || var0 == 72 || var0 == 80 || var0 == 83 || var0 >= 84 && var0 <= 87;
      if (var8 && !var3 && var4 >= 0) {
         int var9 = opposite(var1);
         if (var9 == var5) {
            int var18 = var6 & 3;
            return new Placement.Result(var9, var18, offsetFor(var0, var9, var18, var2));
         }
      }

      if (var4 >= 0 && !var3) {
         String var15 = profileGlobal(var4, var5, var6, var1);
         if (var15 != null) {
            int var10 = opposite(var1);

            for (int var11 = 0; var11 < 4; var11++) {
               int var12 = var6 + var11 & 3;
               String var13 = profileGlobal(var0, var5, var12, var10);
               if (var13 != null && matches(var13, var15)) {
                  return new Placement.Result(var5, var12, var7);
               }
            }
         }
      }

      boolean var16 = (ShapeTable.FLAGS[Math.max(0, Math.min(var0, 116))] & 1) != 0 && var0 < 117;
      int var17 = var16 ? 1 : 0;
      int var19 = var16 ? 0 : 1;
      int var20;
      if (var1 == 1) {
         var20 = var17;
      } else if (var1 == 0) {
         var20 = var19;
      } else if (var3) {
         var20 = opposite(var1);
      } else if (var2.y > 0.0) {
         var20 = var19;
      } else {
         var20 = var17;
      }

      int var21 = turnFor(var20, var2, var0 < 117 ? ShapeTable.SYM[var0] : 2);
      int var14 = 0;
      if (var0 < 117 && (ShapeTable.FLAGS[var0] & 2) != 0) {
         var14 = offsetFor(var0, var20, var21, var2);
      }

      return new Placement.Result(var20, var21, var14);
   }

   static int opposite(int var0) {
      return var0 ^ 1;
   }

   static int turnFor(int var0, V3 var1, int var2) {
      V3 var3 = M3.SIDE_TURN[var0][0].imul(var1.x, var1.y, var1.z);
      double var4 = var3.x;
      double var6 = var3.z;
      switch (var2) {
         case 0:
            if (var6 > 0.0) {
               return var4 < 0.0 ? 0 : 1;
            }

            return var4 > 0.0 ? 2 : 3;
         case 1:
            if (Math.abs(var6) > Math.abs(var4)) {
               return var6 < 0.0 ? 2 : 0;
            }

            return var4 > 0.0 ? 1 : 3;
         case 2:
            return 0;
         default:
            return 0;
      }
   }

   static int offsetFor(int var0, int var1, int var2, V3 var3) {
      V3 var4 = M3.SIDE_TURN[var1][var2].imul(var3.x, var3.y, var3.z);
      boolean var7 = var0 == 70 || var0 == 71 || var0 == 72 || var0 == 80 || var0 == 83 || var0 >= 84 && var0 <= 87;
      double var5;
      if (var7) {
         var5 = 0.375;
      } else {
         double var8 = 1.0;
         double var10 = -1.0;

         for (double[] var15 : ObjModel.get(ShapeTable.MODEL[var0]).boxesOrBounds()) {
            var8 = Math.min(var8, var15[0]);
            var10 = Math.max(var10, var15[3]);
         }

         var5 = 0.5 * (1.0 - (var10 - var8));
      }

      if (var4.x < 0.0) {
         var5 = -var5;
      }

      return (int)Math.round(var5 * 16.0);
   }

   public static int zoneHit(int var0, V3 var1) {
      double var2 = 0.25;
      if (var1.x <= -var2 && var0 != 4) {
         return 4;
      } else if (var1.x >= var2 && var0 != 5) {
         return 5;
      } else if (var1.y <= -var2 && var0 != 0) {
         return 0;
      } else if (var1.y >= var2 && var0 != 1) {
         return 1;
      } else if (var1.z <= -var2 && var0 != 2) {
         return 2;
      } else {
         return var1.z >= var2 && var0 != 3 ? 3 : -1;
      }
   }

   public static boolean acceptsCladding(int var0) {
      int var1 = ShapeTable.kind(var0);
      if (var1 == 1) {
         return true;
      } else {
         if (var1 == 2) {
            ObjModel var2 = ObjModel.get(ShapeTable.MODEL[var0]);
            if (var2.faces != null) {
               for (ObjModel.FaceData var6 : var2.faces) {
                  if (var6.texture >= 2) {
                     return true;
                  }
               }
            }
         }

         return false;
      }
   }

   static {
      OPP.put("R:Left", "R:Right");
      OPP.put("R:Right", "R:Left");
      OPP.put("G:LeftEnd", "G:RightEnd");
      OPP.put("G:RightEnd", "G:LeftEnd");
      OPP.put("G:OffsetBottom", "G:OffsetTop");
      OPP.put("G:OffsetTop", "G:OffsetBottom");
   }

   public static record Result(int side, int turn, int offX) {
   }
}
