"""Video kamera mengitari model 3D: blender -b -P tools/putar_wiring3d.py -- <proyek>/app/src/main/assets/alat3d.mp4"""
import math, pathlib, sys
import bpy
from mathutils import Vector

asli = pathlib.Path(__file__).with_name("buat_wiring3d.py").read_text(encoding="utf-8")
exec(asli.replace("bpy.ops.render.render(write_still=True)", ""))

pusat = P(580, 1150)
N = 120
for t in [o for o in sc.collection.objects if o.type == "FONT" or o.name.startswith("l")]:
    c = t.constraints.new("COPY_ROTATION")
    c.target = kamera
for f in range(N):
    az = math.pi + math.radians(40) * math.sin(f / N * math.tau)
    miring = math.radians(34 + 12 * (1 - math.cos(f / N * math.tau)) / 2)
    arah = Vector((math.sin(miring) * math.sin(az), -math.sin(miring) * math.cos(az), math.cos(miring)))
    kamera.location = pusat + arah * 60
    kamera.rotation_euler = (miring, 0, az)
    kamera.keyframe_insert("location", frame=f + 1)
    kamera.keyframe_insert("rotation_euler", frame=f + 1)
cam.ortho_scale = 44
sc.frame_start, sc.frame_end, sc.render.fps = 1, N, 20
r = sc.render
r.resolution_x, r.resolution_y = 1080, 900
r.resolution_percentage = 100
d.render_aa = "8"
r.image_settings.file_format = "FFMPEG"
r.ffmpeg.format, r.ffmpeg.codec, r.ffmpeg.constant_rate_factor = "MPEG4", "H264", "MEDIUM"
r.filepath = sys.argv[sys.argv.index("--") + 1]
bpy.ops.render.render(animation=True)
