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

An optional `flare_offset` on a Car adds a second, wider arc just outside
each wheel-arch cutout - a thin double-line flare, for a body style whose
reference has pronounced flared arches (the G-Wagon's boxy flares, the
911 GT3's track-width fenders) rather than a plain single-line cutout.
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
    # Porsche 911 GT3: traced 1:1 from the user's reference sketch
    # (tmp/szkic_911_gt3.webp) via per-column outer-silhouette extents
    # (car_mask = ink OR any enclosed hole, so the wing - drawn solid in
    # the source - and the window/hub holes don't distort the outer
    # trace either way) plus enclosed-region bboxes for the window and
    # headlight, same technique as the G-Wagon. A big rear wing on struts,
    # aggressive double-line flared arches (flare_offset) and a slim
    # angular headlight. Nose on the right.
    Car(
        id="porsche_911", label="car_porsche_911", name="Porsche 911 GT3",
        sill=230.0, arch_pad=12.0, flare_offset=6.0,
        wheels=[(243.0, 178.0, 72.0), (740.0, 177.0, 73.0)],
        top_spec=[
            ('M', (45, 185)),
            ('L', (48, 182)),
            ('L', (49, 129)),
            ('L', (57, 118)),
            ('L', (70, 112)),
            ('L', (71, 42)),
            ('L', (72, 40)),
            ('L', (83, 40)),
            ('L', (85, 35)),
            ('L', (97, 31)),
            ('L', (110, 30)),
            ('L', (154, 31)),
            ('L', (167, 35)),
            ('L', (188, 56)),
            ('L', (191, 56)),
            ('L', (230, 40)),
            ('L', (296, 20)),
            ('L', (344, 8)),
            ('L', (355, 8)),
            ('L', (364, 5)),
            ('L', (407, 0)),
            ('L', (456, 0)),
            ('L', (480, 3)),
            ('L', (511, 9)),
            ('L', (548, 22)),
            ('L', (589, 40)),
            ('L', (624, 59)),
            ('L', (653, 77)),
            ('L', (699, 77)),
            ('L', (744, 83)),
            ('L', (794, 87)),
            ('L', (817, 92)),
            ('L', (837, 102)),
            ('L', (854, 116)),
            ('L', (878, 125)),
            ('L', (903, 138)),
            ('L', (933, 159)),
            ('L', (940, 169)),
            ('L', (920, 196)),
            ('L', (860, 228)),
        ],
        detail_specs=[
            # greenhouse: rear/blue + front/pink window panels plus the
            # small forward quarter-light, as one continuous glass strip
            [('M', (273, 40)), ('L', (387, 34)), ('L', (500, 27)), ('L', (600, 55)),
             ('L', (500, 68)), ('L', (387, 76)), ('L', (273, 75)), ('L', (273, 40))],
            # side mirror, at the quarter-light's leading edge
            [('M', (610, 60)), ('L', (628, 70)), ('L', (606, 76)), ('L', (610, 60))],
            # headlight
            [('M', (795, 90)), ('L', (832, 95)), ('L', (828, 125)),
             ('L', (790, 120)), ('L', (795, 90))],
            # side skirt / rocker, between the flares
            [('M', (345, 224)), ('L', (645, 224))],
        ]),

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
    # wedge, no curves. Retraced from the user's reference sketch: unlike
    # the first pass, the whole nose is ONE straight plane from the bumper
    # tip to the roof peak, and the whole roof/bed is another, much
    # shallower one from the peak to a short, near-vertical tail - the
    # sketch's two defining flat planes - rather than a multi-segment
    # curve-approximating nose.
    Car(
        id="tesla_cybertruck", label="car_tesla_cybertruck", name="Tesla Cybertruck",
        sill=196.0, arch_pad=16.0,
        wheels=[(311.0, 175.0, 75.0), (829.0, 175.0, 75.0)],
        top_spec=[
            ('M', (215, 70)),
            ('L', (634, 20)),
            ('L', (945, 120)),
        ],
        detail_specs=[
            [('M', (700, 52)), ('L', (634, 38)), ('L', (440, 46)),
             ('L', (440, 118)), ('L', (700, 95)), ('L', (700, 52))],
            [('M', (660, 40)), ('L', (590, 116))],
        ]),
]

BY_ID = {c.id: c for c in CARS}
