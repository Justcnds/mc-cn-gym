package com.cngym.hot;

import com.cngym.shell.GymBridge;
import net.minecraft.class_1921;
import net.minecraft.class_2960;
import net.minecraft.class_4587;
import net.minecraft.class_4588;
import net.minecraft.class_4597;
import net.minecraft.class_4608;
import org.joml.Matrix3f;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Lightweight native Blender .obj triangulated mesh loader & renderer.
 * Renders our real Blender-modeled 3D Dumbbell (dumbbell.obj + dumbbell_tex.png)
 * using standard RenderLayer.getEntityCutoutNoCull (100% compatible with Vanilla, Sodium, and Iris!).
 */
public final class GymObjMeshRenderer {
    private static final class_2960 TEX_DUMBBELL = new class_2960(GymBridge.MOD_ID, "textures/entity/dumbbell_tex.png");
    private static final String OBJ_RESOURCE = "/assets/cngym/models/obj/dumbbell.obj";

    // Packed triangles: 8 floats per vertex (x, y, z, u, v, nx, ny, nz), 3 vertices per tri
    private float[] vertexData = null;
    private int triCount = 0;
    private boolean loadAttempted = false;

    private void ensureLoaded() {
        if (loadAttempted) return;
        loadAttempted = true;

        List<float[]> verts = new ArrayList<>();
        List<float[]> uvs = new ArrayList<>();
        List<float[]> norms = new ArrayList<>();
        List<Float> packed = new ArrayList<>();

        try (InputStream in = GymBridge.class.getResourceAsStream(OBJ_RESOURCE)) {
            if (in == null) {
                System.err.println("[CnGym] Missing OBJ resource: " + OBJ_RESOURCE);
                return;
            }
            try (BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    line = line.trim();
                    if (line.isEmpty() || line.startsWith("#")) continue;
                    if (line.startsWith("v ")) {
                        String[] p = line.split("\\s+");
                        if (p.length >= 4) {
                            verts.add(new float[]{Float.parseFloat(p[1]), Float.parseFloat(p[2]), Float.parseFloat(p[3])});
                        }
                    } else if (line.startsWith("vt ")) {
                        String[] p = line.split("\\s+");
                        if (p.length >= 3) {
                            uvs.add(new float[]{Float.parseFloat(p[1]), 1.0f - Float.parseFloat(p[2])});
                        }
                    } else if (line.startsWith("vn ")) {
                        String[] p = line.split("\\s+");
                        if (p.length >= 4) {
                            norms.add(new float[]{Float.parseFloat(p[1]), Float.parseFloat(p[2]), Float.parseFloat(p[3])});
                        }
                    } else if (line.startsWith("f ")) {
                        String[] p = line.split("\\s+");
                        if (p.length >= 4) {
                            // Fan-triangulate polygon
                            for (int i = 2; i < p.length - 1; i++) {
                                emitFaceVertex(p[1], verts, uvs, norms, packed);
                                emitFaceVertex(p[i], verts, uvs, norms, packed);
                                emitFaceVertex(p[i + 1], verts, uvs, norms, packed);
                            }
                        }
                    }
                }
            }
            vertexData = new float[packed.size()];
            for (int i = 0; i < packed.size(); i++) vertexData[i] = packed.get(i);
            triCount = vertexData.length / 24;
            System.out.println("[CnGym] Loaded Blender dumbbell.obj: " + triCount + " triangles!");
        } catch (Throwable t) {
            System.err.println("[CnGym] Failed loading dumbbell.obj: " + t.getMessage());
        }
    }

    private static void emitFaceVertex(String token, List<float[]> verts, List<float[]> uvs,
                                       List<float[]> norms, List<Float> out) {
        String[] idx = token.split("/");
        int vi = Integer.parseInt(idx[0]) - 1;
        int ti = (idx.length > 1 && !idx[1].isEmpty()) ? (Integer.parseInt(idx[1]) - 1) : -1;
        int ni = (idx.length > 2 && !idx[2].isEmpty()) ? (Integer.parseInt(idx[2]) - 1) : -1;

        float[] v = (vi >= 0 && vi < verts.size()) ? verts.get(vi) : new float[]{0, 0, 0};
        float[] t = (ti >= 0 && ti < uvs.size()) ? uvs.get(ti) : new float[]{0.2f, 0.2f};
        float[] n = (ni >= 0 && ni < norms.size()) ? norms.get(ni) : new float[]{0, 1, 0};

        out.add(v[0]); out.add(v[1]); out.add(v[2]);
        out.add(t[0]); out.add(t[1]);
        out.add(n[0]); out.add(n[1]); out.add(n[2]);
    }

    /**
     * Renders the Blender 3D Dumbbell at the current MatrixStack transform.
     * Note: Minecraft's entity VertexConsumer draws QUADS (4 vertices), so we emit each triangle
     * as a degenerate quad (v0, v1, v2, v2) which works 100% natively with Vanilla, Sodium, and Iris!
     */
    public void render(class_4587 matrices, class_4597 consumers, int light) {
        ensureLoaded();
        if (vertexData == null || triCount <= 0) return;

        class_4588 vc = consumers.getBuffer(class_1921.method_23578(TEX_DUMBBELL));
        Matrix4f mat = matrices.method_23760().method_23761();
        Matrix3f nMat = matrices.method_23760().method_23762();
        Vector3f tmpN = new Vector3f();

        for (int t = 0; t < triCount; t++) {
            int base = t * 24;
            emitVertex(vc, mat, nMat, tmpN, base, light);
            emitVertex(vc, mat, nMat, tmpN, base + 8, light);
            emitVertex(vc, mat, nMat, tmpN, base + 16, light);
            emitVertex(vc, mat, nMat, tmpN, base + 16, light); // degenerate 4th vertex -> quad
        }
    }

    private void emitVertex(class_4588 vc, Matrix4f mat, Matrix3f nMat, Vector3f tmpN, int off, int light) {
        float x = vertexData[off];
        float y = vertexData[off + 1];
        float z = vertexData[off + 2];
        float u = vertexData[off + 3];
        float v = vertexData[off + 4];
        tmpN.set(vertexData[off + 5], vertexData[off + 6], vertexData[off + 7]).mul(nMat).normalize();

        // Subtle directional shading for crisp metallic 3D depth
        float shade = 0.72f + 0.28f * Math.max(0f, tmpN.y * 0.65f + 0.35f);
        int c = Math.max(120, Math.min(255, Math.round(255f * shade)));

        vc.method_22918(mat, x, y, z)
          .method_1336(c, c, c, 255)
          .method_22913(u, v)
          .method_22922(class_4608.field_21444)
          .method_22916(light)
          .method_22914(tmpN.x, tmpN.y, tmpN.z)
          .method_1344();
    }
}
