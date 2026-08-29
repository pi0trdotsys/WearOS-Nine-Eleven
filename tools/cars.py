"""Silhouette profiles for the selectable cars.

Visual language matches the approved TypeScript mockups
(wear-os-car-mockups/src/components/watchface/CarSilhouette.tsx +
cars.ts): each car is one filled body path plus an optional thin
"detail" crease, wheels drawn generically by the renderer (tyre ring,
punched-out hub gap, hub, eight spokes) rather than per-car. Ambient
mode strokes the same body outline with no fill and draws a plain
circle per wheel - also handled generically, in tools/gen_art.py.

Body geometry differs from the mockup's own authoring approach in one
way: a car is specified as a `top_spec` (the roofline/hood/nose/tail,
from one wheel's sill point to the other's) plus a `sill` height and
per-wheel radius. `body()` then constructs the full closed silhouette
itself, sweeping a wheel-arch bulge into the underbody at each wheel so
the tyre always sits inside a matching cutout rather than floating
against a straight closing edge - the mistake a first pass at this made.

These are original silhouettes, proportioned to evoke a body style by
its defining stance (roofline height and set-back, wheelbase-to-overhang
ratio, waistline, nose/tail treatment, ride height). None traces a
photograph, and none carries a badge, wordmark or model-specific
ornament. The display name is descriptive only and never rendered on
the watch face itself - it appears solely in the watch face editor's
picker, exactly like the mockup's own `CarSpec.name` contract.

Coordinate space per profile: x 0..1000 (0 = tail, 1000 = nose),
y 0..height (0 = highest point, larger y = lower / closer to the ground).
"""

import math


def cubic(p0, p1, p2, p3, n=48):
    out = []
    for i in range(1, n + 1):
        t = i / n
        u = 1 - t
        out.append((
            u ** 3 * p0[0] + 3 * u * u * t * p1[0] + 3 * u * t * t * p2[0] + t ** 3 * p3[0],
            u ** 3 * p0[1] + 3 * u * u * t * p1[1] + 3 * u * t * t * p2[1] + t ** 3 * p3[1],
        ))
    return out


def build(spec):
    pts, cur = [], None
    for cmd in spec:
        if cmd[0] in ('M', 'L'):
            cur = cmd[1]
            pts.append(cur)
        else:
            seg = cubic(cur, cmd[1], cmd[2], cmd[3])
            pts.extend(seg)
            cur = seg[-1]
    return pts


def arc(cx, cy, r, a0, a1, n=56):
    return [(cx + r * math.cos(math.radians(a0 + (a1 - a0) * i / n)),
             cy + r * math.sin(math.radians(a0 + (a1 - a0) * i / n)))
            for i in range(n + 1)]


def wheel_arch(cx, cy, r, sill):
    """Arch cutout: enters and leaves at the sill line, bulging upward
    over the wheel so the tyre always sits inside matching bodywork."""
    dy = sill - cy
    dx = math.sqrt(max(r * r - dy * dy, 1.0))
    a0 = math.degrees(math.atan2(dy, dx))
    return arc(cx, cy, r, a0, -(180 + a0))


class Car:
    def __init__(self, **kw):
        self.__dict__.update(kw)

    def top(self):
        return build(self.top_spec)

    def _sill_point(self, cx, cy, r, side):
        """Where a wheel arch of radius r meets the sill line, on the near
        (side=-1) or far (side=+1) edge of the wheel."""
        dx = math.sqrt(max(r * r - (self.sill - cy) ** 2, 1.0))
        return (cx + side * dx, self.sill)

    def body(self):
        """Rear sill point -> top() -> front sill point -> front arch
        (outer to inner) -> straight underbody -> rear arch (inner to
        outer, closing the loop). Explicit sill points at both joins, so
        the polygon never backtracks over itself regardless of how close
        `top_spec`'s own endpoints land - the mistake a first pass made,
        which showed up as wheels rendering detached from the body.
        """
        (rcx, rcy, rr), (fcx, fcy, fr) = self.wheels
        rr, fr = rr + self.arch_pad, fr + self.arch_pad
        r_outer = self._sill_point(rcx, rcy, rr, -1)
        r_inner = self._sill_point(rcx, rcy, rr, +1)
        f_outer = self._sill_point(fcx, fcy, fr, +1)
        f_inner = self._sill_point(fcx, fcy, fr, -1)

        pts = [r_outer] + self.top() + [f_outer]
        pts += wheel_arch(fcx, fcy, fr, self.sill)  # f_outer -> f_inner
        pts.append(r_inner)                          # flat underbody run
        pts += wheel_arch(rcx, rcy, rr, self.sill)  # r_inner -> r_outer
        return pts

    def details(self):
        """List of open polylines - hairline creases, never filled."""
        out = [build(spec) for spec in (self.detail_specs or [])]
        flare = getattr(self, 'flare_offset', None)
        if flare is not None:
            (rcx, rcy, rr), (fcx, fcy, fr) = self.wheels
            out.append(wheel_arch(rcx, rcy, rr + self.arch_pad + flare, self.sill))
            out.append(wheel_arch(fcx, fcy, fr + self.arch_pad + flare, self.sill))
        return out


CARS = [
    # ======================================================================
    # Porsche 911: traced 1:1 from the user's sketch (tmp/szkic_911.webp) via
    # .tmp/trace_to_spec.py. Dense polyline, no Bezier smoothing, so the
    # rendered silhouette follows the drawing exactly. Nose on the right.
    Car(
        id="porsche_911", label="car_porsche_911", name="Porsche 911 GT",
        sill=196.0, arch_pad=6.0,
        wheels=[(286.0, 176.0, 50.0), (729.0, 176.0, 50.0)],
        top_spec=[
            ('M', (233, 196)),
            ('L', (115, 189)),
            ('L', (115, 122)),
            ('L', (126, 107)),
            ('L', (137, 91)),
            ('L', (148, 87)),
            ('L', (158, 83)),
            ('L', (169, 79)),
            ('L', (180, 74)),
            ('L', (190, 70)),
            ('L', (201, 66)),
            ('L', (212, 62)),
            ('L', (223, 59)),
            ('L', (233, 55)),
            ('L', (244, 51)),
            ('L', (255, 48)),
            ('L', (266, 45)),
            ('L', (276, 41)),
            ('L', (287, 38)),
            ('L', (298, 35)),
            ('L', (309, 33)),
            ('L', (319, 30)),
            ('L', (330, 28)),
            ('L', (341, 26)),
            ('L', (351, 23)),
            ('L', (362, 21)),
            ('L', (373, 19)),
            ('L', (384, 18)),
            ('L', (394, 16)),
            ('L', (405, 15)),
            ('L', (416, 14)),
            ('L', (427, 13)),
            ('L', (437, 13)),
            ('L', (448, 12)),
            ('L', (459, 12)),
            ('L', (470, 12)),
            ('L', (480, 13)),
            ('L', (491, 13)),
            ('L', (502, 14)),
            ('L', (513, 16)),
            ('L', (523, 18)),
            ('L', (534, 21)),
            ('L', (545, 24)),
            ('L', (555, 28)),
            ('L', (566, 33)),
            ('L', (577, 38)),
            ('L', (588, 43)),
            ('L', (598, 48)),
            ('L', (609, 54)),
            ('L', (620, 59)),
            ('L', (631, 65)),
            ('L', (641, 71)),
            ('L', (652, 76)),
            ('L', (663, 82)),
            ('L', (674, 83)),
            ('L', (684, 85)),
            ('L', (695, 86)),
            ('L', (706, 89)),
            ('L', (717, 90)),
            ('L', (727, 91)),
            ('L', (738, 92)),
            ('L', (749, 93)),
            ('L', (759, 94)),
            ('L', (770, 96)),
            ('L', (781, 98)),
            ('L', (792, 101)),
            ('L', (802, 105)),
            ('L', (813, 111)),
            ('L', (824, 119)),
            ('L', (835, 124)),
            ('L', (845, 129)),
            ('L', (856, 134)),
            ('L', (867, 140)),
            ('L', (878, 147)),
            ('L', (888, 159)),
            ('L', (888, 173)),
            ('L', (782, 196)),
        ],
        detail_specs=[]),

    # ======================================================================
    # Mercedes G-Wagon: boxy 4x4 - long flat roof, near-vertical windscreen,
    # flat hood, blunt vertical nose, and a spare-wheel cover panel on the
    # tailgate. Nose on the right. Traced from tmp/szkic_g-wagon.png (body
    # outline via per-column ink extents, wheels/spare-wheel-panel/windows/
    # lamps via connected-component + enclosed-region labelling - the
    # sketch's wheels hang below the sill rather than the arches bulging
    # above it, which is why the column-scan arch auto-detect used for the
    # other cars didn't apply here).
    Car(
        id="g_wagen", label="car_g_wagen", name="Mercedes G-Wagon",
        sill=243.0, arch_pad=10.6, flare_offset=4.0,
        wheels=[(311.0, 239.0, 58.5), (710.0, 239.0, 58.5)],
        top_spec=[
            ('M', (234, 234)),
            ('L', (215, 182)),
            ('L', (167, 177)),
            ('L', (164, 80)),
            ('L', (168, 74)),
            ('L', (200, 74)),
            ('L', (203, 78)),
            ('L', (223, 48)),
            ('L', (230, 27)),
            ('L', (239, 21)),
            ('L', (276, 19)),
            ('L', (278, 18)),
            ('L', (483, 18)),
            ('L', (485, 19)),
            ('L', (519, 19)),
            ('L', (520, 21)),
            ('L', (540, 21)),
            ('L', (563, 25)),
            ('L', (582, 34)),
            ('L', (586, 48)),
            ('L', (621, 106)),
            ('L', (628, 113)),
            ('L', (767, 122)),
            ('L', (800, 129)),
            ('L', (806, 133)),
            ('L', (811, 142)),
            ('L', (816, 144)),
            ('L', (818, 149)),
            ('L', (820, 195)),
            ('L', (829, 197)),
            ('L', (836, 202)),
        ],
        detail_specs=[
            # greenhouse: front door, rear door, rear-quarter windows
            [('M', (485, 46)), ('L', (485, 200)), ('L', (490, 205)), ('L', (555, 205)),
             ('L', (560, 200)), ('L', (560, 46)), ('L', (555, 41)), ('L', (490, 41)), ('L', (485, 46))],
            [('M', (362, 46)), ('L', (362, 195)), ('L', (367, 200)), ('L', (462, 200)),
             ('L', (467, 195)), ('L', (467, 46)), ('L', (462, 41)), ('L', (367, 41)), ('L', (362, 46))],
            [('M', (230, 45)), ('L', (230, 122)), ('L', (234, 126)), ('L', (350, 126)),
             ('L', (354, 122)), ('L', (354, 45)), ('L', (350, 41)), ('L', (234, 41)), ('L', (230, 45))],
            # door shut lines, beltline to rocker (short of the wheel arches)
            [('M', (474, 41)), ('L', (474, 195))],
            [('M', (359, 41)), ('L', (359, 190))],
            # side mirror, perched at the A-pillar base
            [('M', (600, 28)), ('L', (632, 43)), ('L', (614, 58)), ('L', (600, 28))],
            # headlight capsule and foglamp, front bumper corner
            [('M', (786, 150)), ('L', (786, 185)), ('L', (792, 191)), ('L', (809, 191)),
             ('L', (815, 185)), ('L', (815, 150)), ('L', (809, 144)), ('L', (792, 144)), ('L', (786, 150))],
            [('M', (797, 209)), ('L', (797, 219)), ('L', (799, 222)), ('L', (811, 222)),
             ('L', (813, 219)), ('L', (813, 209)), ('L', (811, 206)), ('L', (799, 206)), ('L', (797, 209))],
            # spare-wheel cover panel on the tailgate
            [('M', (239, 56)), ('L', (239, 109)), ('L', (247, 117)), ('L', (337, 117)),
             ('L', (345, 109)), ('L', (345, 56)), ('L', (337, 48)), ('L', (247, 48)), ('L', (239, 56))],
        ]),

    # ======================================================================
    # Cybertruck: a long, near-flat bed climbing gently to the roof peak, a
    # steep raked windscreen, flat bonnet and a blunt nose - one big angular
    # wedge, no curves.
    Car(
        id="tesla_cybertruck", label="car_tesla_cybertruck", name="Tesla Cybertruck",
        sill=196.0, arch_pad=14.0,
        wheels=[(260.0, 168.0, 62.0), (800.0, 168.0, 62.0)],
        top_spec=[
            ('M', (44, 196)),
            ('L', (44, 74)),
            ('L', (560, 28)),
            ('L', (700, 92)),
            ('L', (900, 122)),
            ('L', (948, 196)),
            ('L', (922, 196)),
        ],
        detail_specs=[
            [('M', (70, 126)), ('L', (330, 102)), ('L', (600, 80))],
            [('M', (600, 76)), ('L', (660, 92))],
            [('M', (620, 86)), ('L', (620, 168))],
        ]),
]

BY_ID = {c.id: c for c in CARS}
