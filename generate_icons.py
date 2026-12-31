#!/usr/bin/env python3
"""Generate crisp anti-aliased Free Movies aurora glass PNG launcher icons (stdlib only)."""

import math
import os
import struct
import zlib

DENSITIES = {
    "mipmap-mdpi": 48,
    "mipmap-hdpi": 72,
    "mipmap-xhdpi": 96,
    "mipmap-xxhdpi": 144,
    "mipmap-xxxhdpi": 192,
}


def clamp01(v):
    return 0.0 if v < 0.0 else (1.0 if v > 1.0 else v)


def blend(dst, src):
    sa = clamp01(src[3])
    da = clamp01(dst[3])
    out_a = sa + da * (1.0 - sa)
    if out_a <= 1e-6:
        return (0.0, 0.0, 0.0, 0.0)
    r = (src[0] * sa + dst[0] * da * (1.0 - sa)) / out_a
    g = (src[1] * sa + dst[1] * da * (1.0 - sa)) / out_a
    b = (src[2] * sa + dst[2] * da * (1.0 - sa)) / out_a
    return (r, g, b, out_a)


def radial_orb(u, v, cx, cy, radius, rgb, peak_alpha):
    d = math.hypot(u - cx, v - cy) / radius
    if d >= 1.0:
        return None
    t = (1.0 - d) ** 1.8
    return (rgb[0], rgb[1], rgb[2], peak_alpha * t)


def sd_triangle(px, py, ax, ay, bx, by, cx, cy):
    """Signed distance to triangle (negative inside)."""
    edges = [(ax, ay, bx, by), (bx, by, cx, cy), (cx, cy, ax, ay)]
    min_d = 1e9
    for x1, y1, x2, y2 in edges:
        ex, ey = x2 - x1, y2 - y1
        wx, wy = px - x1, py - y1
        denom = ex * ex + ey * ey
        h = clamp01((wx * ex + wy * ey) / denom)
        dx, dy = wx - ex * h, wy - ey * h
        min_d = min(min_d, math.hypot(dx, dy))
    s1 = (px - bx) * (ay - by) - (ax - bx) * (py - by)
    s2 = (px - cx) * (by - cy) - (bx - cx) * (py - cy)
    s3 = (px - ax) * (cy - ay) - (cx - ax) * (py - ay)
    inside = not (((s1 < 0) or (s2 < 0) or (s3 < 0)) and ((s1 > 0) or (s2 > 0) or (s3 > 0)))
    return -min_d if inside else min_d


def render_icon(size, is_round):
    samples = 2 if size >= 256 else 4
    rows = []
    # Exact rounded play triangle proportions from the Free Movies SVG
    ax, ay = 0.435, 0.375
    bx, by = 0.640, 0.500
    cx, cy = 0.435, 0.625
    tri_round = 0.028
    r_corner = 0.22
    circle_r = 0.275
    stroke_half = 0.011

    bg_base = (11 / 255.0, 10 / 255.0, 36 / 255.0, 1.0)      # #0B0A24
    violet = (124 / 255.0, 58 / 255.0, 237 / 255.0)           # #7C3AED
    pink = (236 / 255.0, 72 / 255.0, 153 / 255.0)             # #EC4899
    cyan = (6 / 255.0, 182 / 255.0, 212 / 255.0)              # #06B6D4
    sky = (125 / 255.0, 211 / 255.0, 252 / 255.0)             # #7DD3FC

    for y in range(size):
        row = bytearray([0])
        for x in range(size):
            ar = ag = ab = aa = 0.0
            for sy in range(samples):
                for sx in range(samples):
                    u = (x + (sx + 0.5) / samples) / size
                    v = (y + (sy + 0.5) / samples) / size
                    dx = u - 0.5
                    dy = v - 0.5
                    dist = math.hypot(dx, dy)

                    if is_round:
                        inside_bg = dist <= 0.48
                    else:
                        qx = max(abs(dx) - (0.48 - r_corner), 0.0)
                        qy = max(abs(dy) - (0.48 - r_corner), 0.0)
                        inside_bg = math.hypot(qx, qy) <= r_corner

                    if not inside_bg:
                        c = (0.0, 0.0, 0.0, 0.0)
                    else:
                        c = bg_base
                        # Aurora orbs
                        for orb in (
                            radial_orb(u, v, 0.22, 0.24, 0.54, violet, 0.85),
                            radial_orb(u, v, 0.78, 0.22, 0.46, pink, 0.70),
                            radial_orb(u, v, 0.78, 0.78, 0.56, cyan, 0.85),
                        ):
                            if orb is not None:
                                c = blend(c, orb)

                        # Subtle outer ripple ring
                        if abs(dist - 0.355) <= 0.006:
                            c = blend(c, (1.0, 1.0, 1.0, 0.28))

                        # Glossy frosted glass play circle fill + top specular dome + bottom cyan bounce
                        if dist <= circle_r:
                            gx = (u - 0.415) / (circle_r * 1.6)
                            gy = (v - 0.375) / (circle_r * 1.6)
                            gd = clamp01(math.hypot(gx, gy))
                            base_a = 0.50 * (1.0 - gd) + 0.16 * gd
                            c = blend(c, (1.0, 1.0, 1.0, base_a * 0.65))
                            # Top curved glossy dome highlight
                            dh = math.hypot((u - 0.5) / 0.21, (v - 0.365) / 0.115)
                            if dh < 1.0 and v < 0.475:
                                dome_t = (1.0 - dh) ** 1.3 * clamp01((0.475 - v) / 0.16)
                                c = blend(c, (1.0, 1.0, 1.0, 0.72 * dome_t))
                            # Subtle bottom cyan bounce reflection
                            bh = math.hypot((u - 0.53) / 0.18, (v - 0.695) / 0.08)
                            if bh < 1.0:
                                c = blend(c, (103 / 255.0, 232 / 255.0, 249 / 255.0, 0.40 * (1.0 - bh)))

                        # Crisp white -> transparent -> sky-cyan gradient border
                        if abs(dist - circle_r) <= stroke_half:
                            diag = clamp01((u - 0.225) / 0.55 * 0.5 + (v - 0.225) / 0.55 * 0.5)
                            if diag < 0.5:
                                k = diag / 0.5
                                br = (1.0, 1.0, 1.0, 0.96 * (1.0 - k) + 0.24 * k)
                            else:
                                k = (diag - 0.5) / 0.5
                                br = (
                                    1.0 * (1.0 - k) + sky[0] * k,
                                    1.0 * (1.0 - k) + sky[1] * k,
                                    1.0 * (1.0 - k) + sky[2] * k,
                                    0.24 * (1.0 - k) + 0.92 * k,
                                )
                            c = blend(c, br)

                        # Subtle drop shadow behind play triangle
                        if sd_triangle(u, v - 0.014, ax, ay, bx, by, cx, cy) <= tri_round:
                            c = blend(c, (6 / 255.0, 4 / 255.0, 28 / 255.0, 0.40))

                        # Rounded white play triangle
                        if sd_triangle(u, v, ax, ay, bx, by, cx, cy) <= tri_round:
                            c = blend(c, (1.0, 1.0, 1.0, 1.0))

                    ar += c[0]
                    ag += c[1]
                    ab += c[2]
                    aa += c[3]

            n = samples * samples
            row.extend([
                int(round(clamp01(ar / n) * 255)),
                int(round(clamp01(ag / n) * 255)),
                int(round(clamp01(ab / n) * 255)),
                int(round(clamp01(aa / n) * 255)),
            ])
        rows.append(bytes(row))
    return b"".join(rows)


def encode_png(width, height, raw_rows):
    def chunk(tag, data):
        crc = zlib.crc32(tag + data) & 0xFFFFFFFF
        return struct.pack(">I", len(data)) + tag + data + struct.pack(">I", crc)

    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    idat = zlib.compress(raw_rows, level=9)
    return b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", idat) + chunk(b"IEND", b"")


def write_png(path, width, height, raw_rows):
    with open(path, "wb") as f:
        f.write(encode_png(width, height, raw_rows))


def write_ico(path, images):
    """Write a multi-size Windows .ico containing PNG-encoded frames."""
    count = len(images)
    header = struct.pack("<HHH", 0, 1, count)
    offset = 6 + 16 * count
    entries = []
    blobs = []
    for size, png_bytes in images:
        dim = 0 if size >= 256 else size
        entries.append(struct.pack("<BBBBHHII", dim, dim, 0, 0, 1, 32, len(png_bytes), offset))
        blobs.append(png_bytes)
        offset += len(png_bytes)
    with open(path, "wb") as f:
        f.write(header)
        for entry in entries:
            f.write(entry)
        for blob in blobs:
            f.write(blob)


def main():
    root_dir = os.path.dirname(os.path.abspath(__file__))
    res_dir = os.path.join(root_dir, "res")
    for folder, size in DENSITIES.items():
        out_dir = os.path.join(res_dir, folder)
        os.makedirs(out_dir, exist_ok=True)
        write_png(os.path.join(out_dir, "ic_launcher.png"), size, size, render_icon(size, False))
        write_png(os.path.join(out_dir, "ic_launcher_round.png"), size, size, render_icon(size, True))
        print(f"Generated {folder} ({size}x{size})")

    desktop_build = os.path.join(root_dir, "desktop", "build")
    os.makedirs(desktop_build, exist_ok=True)
    ico_frames = []
    for size in (16, 32, 48, 64, 128, 256):
        png_data = encode_png(size, size, render_icon(size, False))
        ico_frames.append((size, png_data))
        if size == 256:
            with open(os.path.join(desktop_build, "icon-256.png"), "wb") as f:
                f.write(png_data)
            print("Generated desktop/build/icon-256.png (256x256)")
    write_ico(os.path.join(desktop_build, "icon.ico"), ico_frames)
    print("Generated desktop/build/icon.ico (16..256)")

    icon_512 = encode_png(512, 512, render_icon(512, False))
    with open(os.path.join(desktop_build, "icon.png"), "wb") as f:
        f.write(icon_512)
    print("Generated desktop/build/icon.png (512x512)")


if __name__ == "__main__":
    main()

