import bpy
import bmesh
import math
import os
from mathutils import Matrix

PROJECT = r"E:\cursorProject\mc-cn-gym"
BLEND_OUT = os.path.join(PROJECT, "blender", "dumbbell.blend")
PREVIEW_OUT = os.path.join(PROJECT, "blender", "dumbbell_preview.png")
OBJ_OUT = os.path.join(PROJECT, "src", "shell", "resources", "assets", "cngym", "models", "obj", "dumbbell.obj")
os.makedirs(os.path.dirname(BLEND_OUT), exist_ok=True)
os.makedirs(os.path.dirname(OBJ_OUT), exist_ok=True)

# Clean default scene
bpy.ops.wm.read_factory_settings(use_empty=True)
scene = bpy.context.scene

# Create a single clean mesh via bmesh with explicit UV islands:
# UV top-left (u: 0.05..0.45, v: 0.55..0.95) -> Polished Chrome / Steel (handle & collars)
# UV top-right (u: 0.55..0.95, v: 0.55..0.95) -> Gold Accent Ring (weight trim & emblem)
# UV bottom (u: 0.05..0.95, v: 0.05..0.45) -> Heavy Matte Cast-Iron / Rubber Hex Plates
bm = bmesh.new()
uv_layer = bm.loops.layers.uv.new("UVMap")


def add_cylinder_x(x0, x1, r0, r1, segs, u_range, v_range):
    """Create a smooth frustum/cylinder along X axis from x0 to x1 with clean UVs."""
    ring0 = []
    ring1 = []
    for i in range(segs):
        ang = (2.0 * math.pi * i) / segs + (math.pi / segs)
        cy = math.cos(ang)
        cz = math.sin(ang)
        ring0.append(bm.verts.new((x0, cy * r0, cz * r0)))
        ring1.append(bm.verts.new((x1, cy * r1, cz * r1)))

    u0, u1 = u_range
    v0, v1 = v_range
    # Side quads
    for i in range(segs):
        j = (i + 1) % segs
        f = bm.faces.new((ring0[i], ring0[j], ring1[j], ring1[i]))
        f.smooth = (segs >= 14)
        t0 = u0 + (u1 - u0) * (i / segs)
        t1 = u0 + (u1 - u0) * ((i + 1) / segs)
        uvs = [(t0, v0), (t1, v0), (t1, v1), (t0, v1)]
        for loop, uv in zip(f.loops, uvs):
            loop[uv_layer].uv = uv

    # End caps
    c0 = bm.verts.new((x0, 0.0, 0.0))
    c1 = bm.verts.new((x1, 0.0, 0.0))
    um = (u0 + u1) * 0.5
    vm = (v0 + v1) * 0.5
    ur = (u1 - u0) * 0.42
    vr = (v1 - v0) * 0.42
    for i in range(segs):
        j = (i + 1) % segs
        a0 = (2.0 * math.pi * i) / segs
        a1 = (2.0 * math.pi * j) / segs
        f0 = bm.faces.new((c0, ring0[j], ring0[i]))
        f0.smooth = False
        f0.loops[0][uv_layer].uv = (um, vm)
        f0.loops[1][uv_layer].uv = (um + math.cos(a1) * ur, vm + math.sin(a1) * vr)
        f0.loops[2][uv_layer].uv = (um + math.cos(a0) * ur, vm + math.sin(a0) * vr)

        f1 = bm.faces.new((c1, ring1[i], ring1[j]))
        f1.smooth = False
        f1.loops[0][uv_layer].uv = (um, vm)
        f1.loops[1][uv_layer].uv = (um + math.cos(a0) * ur, vm + math.sin(a0) * vr)
        f1.loops[2][uv_layer].uv = (um + math.cos(a1) * ur, vm + math.sin(a1) * vr)


def add_beveled_plate(cx, thickness, outer_r, bevel, segs, u_range, v_range):
    """Create a realistic beveled gym weight plate centered at X=cx."""
    half = thickness * 0.5
    inner_r = outer_r - bevel
    x_a = cx - half
    x_b = cx - half + bevel
    x_c = cx + half - bevel
    x_d = cx + half
    add_cylinder_x(x_a, x_b, inner_r, outer_r, segs, u_range, v_range)
    add_cylinder_x(x_b, x_c, outer_r, outer_r, segs, u_range, v_range)
    add_cylinder_x(x_c, x_d, outer_r, inner_r, segs, u_range, v_range)


UV_STEEL = (0.04, 0.46), (0.54, 0.96)
UV_GOLD  = (0.54, 0.96), (0.54, 0.96)
UV_IRON  = (0.04, 0.96), (0.04, 0.46)

# 1. Central ergonomic chrome grip bar (total span -0.44 .. +0.44)
add_cylinder_x(-0.44, 0.44, 0.036, 0.036, 16, *UV_STEEL)
# Knurled center grip swell (-0.13 .. +0.13)
add_cylinder_x(-0.13, 0.13, 0.044, 0.044, 16, *UV_STEEL)
# Decorative gold grip-border rings
add_cylinder_x(-0.145, -0.13, 0.048, 0.048, 16, *UV_GOLD)
add_cylinder_x(0.13, 0.145, 0.048, 0.048, 16, *UV_GOLD)

# 2. Inner chrome stop flanges
for side in (-1.0, 1.0):
    add_cylinder_x(side * 0.175, side * 0.205, 0.068, 0.068, 16, *UV_STEEL)

# 3. Heavy double-stacked beveled octagonal gym weight plates on both sides!
for side in (-1.0, 1.0):
    # Inner giant plate (8-sided pro hex dumbbell look, diameter = 0.38!)
    add_beveled_plate(side * 0.265, 0.105, 0.190, 0.022, 8, *UV_IRON)
    # Gold accent separator ring between plates
    add_cylinder_x(side * 0.318, side * 0.332, 0.138, 0.138, 8, *UV_GOLD)
    # Outer secondary plate (slightly smaller & thicker bevel)
    add_beveled_plate(side * 0.380, 0.090, 0.158, 0.020, 8, *UV_IRON)
    # Outer chrome spinlock star-nut cap
    add_cylinder_x(side * 0.425, side * 0.465, 0.060, 0.046, 12, *UV_STEEL)
    add_cylinder_x(side * 0.465, side * 0.480, 0.046, 0.036, 12, *UV_GOLD)

bmesh.ops.recalc_face_normals(bm, faces=bm.faces)
bmesh.ops.triangulate(bm, faces=bm.faces)

mesh = bpy.data.meshes.new("DumbbellMesh")
bm.to_mesh(mesh)
bm.free()

obj = bpy.data.objects.new("Dumbbell", mesh)
scene.collection.objects.link(obj)
bpy.context.view_layer.objects.active = obj
obj.select_set(True)

# Assign simple preview material in Blender so .blend & preview render look sleek
mat = bpy.data.materials.new("DumbbellMat")
mat.use_nodes = True
bsdf = mat.node_tree.nodes.get("Principled BSDF")
if bsdf:
    bsdf.inputs["Base Color"].default_value = (0.18, 0.20, 0.24, 1.0)
    bsdf.inputs["Metallic"].default_value = 0.85
    bsdf.inputs["Roughness"].default_value = 0.32
obj.data.materials.append(mat)

# Save native .blend file!
bpy.ops.wm.save_as_mainfile(filepath=BLEND_OUT)

# Export triangulated .obj with UVs & Normals directly from Blender!
if hasattr(bpy.ops.wm, "obj_export"):
    bpy.ops.wm.obj_export(
        filepath=OBJ_OUT,
        export_selected_objects=True,
        export_uv=True,
        export_normals=True,
        export_materials=False,
        export_triangulated_mesh=True,
        forward_axis='NEGATIVE_Z',
        up_axis='Y'
    )
else:
    bpy.ops.export_scene.obj(
        filepath=OBJ_OUT,
        use_selection=True,
        use_uvs=True,
        use_normals=True,
        use_materials=False,
        use_triangles=True,
        axis_forward='-Z',
        axis_up='Y'
    )

# Render a crisp studio preview image to verify geometry!
cam_data = bpy.data.cameras.new("Cam")
cam_obj = bpy.data.objects.new("Cam", cam_data)
scene.collection.objects.link(cam_obj)
cam_obj.location = (0.72, -0.95, 0.52)
direction = obj.location - cam_obj.location
cam_obj.rotation_euler = direction.to_track_quat('-Z', 'Y').to_euler()
scene.camera = cam_obj

light_data = bpy.data.lights.new("KeyLight", type='AREA')
light_data.energy = 60.0
light_obj = bpy.data.objects.new("KeyLight", light_data)
scene.collection.objects.link(light_obj)
light_obj.location = (1.2, -1.2, 1.6)
light_obj.rotation_euler = (obj.location - light_obj.location).to_track_quat('-Z', 'Y').to_euler()

scene.render.engine = 'BLENDER_EEVEE_NEXT' if 'BLENDER_EEVEE_NEXT' in [e.identifier for e in bpy.types.RenderSettings.bl_rna.properties['engine'].enum_items] else 'BLENDER_EEVEE'
scene.render.resolution_x = 512
scene.render.resolution_y = 512
scene.render.filepath = PREVIEW_OUT
try:
    bpy.ops.render.render(write_still=True)
except Exception as ex:
    print("Preview render skipped:", ex)

print(f"BLENDER_DONE: verts={len(mesh.vertices)}, tris={len(mesh.polygons)}, obj={OBJ_OUT}")
