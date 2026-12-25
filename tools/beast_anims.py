"""Keyframe animations of the eight bosses in beast_models.py, in the notation of boss_anims.py. The lengths are those of the moves in the ...Fight.java files."""
from boss_anims import ANIMS, anim, keys

def add(boss, name, length, *poses, glow=None, ground="feet", loop=False, **tracks):
    ANIMS.setdefault(boss, {})
    anim(boss, name, length, {**(keys(*poses) if poses else {}), **{k.replace("__", ":"): v for k, v in tracks.items()}}, glow=glow, ground=ground, loop=loop)


def plus(*poses):
    out = {}
    for pose in poses:
        out.update(pose)
    return out


def shake(pose, start, end, step=3, parts=("head",), amount=0.05):
    """The same pose again and again, some parts tremble."""
    out = []
    for n, t in enumerate(range(start, end + 1, step)):
        now = dict(pose)
        for part in parts:
            x, y, z = (float(v) for v in now.get(part, "0 0 0").split())
            s = amount if n % 2 else -amount
            now[part] = f"{x + s:.3f} {y - s:.3f} {z + s * 0.6:.3f}"
        out.append((str(t), now))
    return out


def common(boss, prep, shout, slump, hurt, fallen, curled, parts=("head",), ground="feet", sink=0):
    """What every boss does: awaken (100), roar (60), dazed (90) and death (110, on the ground at 70)."""
    glow = "0 1 | 14 2.5 | 24 4.5 | 48 3 | 60 1.4"
    add(boss, "roar", 60, ("0", {}), ("14", prep), ("22!", shout), *shake(shout, 24, 48, parts=parts), ("60", {}), glow=glow, ground=ground)
    add(boss, "awaken", 100, ("0", curled), ("34", curled), ("52", prep), ("62", prep), ("70!", shout), *shake(shout, 72, 90, parts=parts), ("100", {}),
        glow="0 0 | 20 0 | 24 1.5 | 28 .1 | 38 .6 | 52 2 | 70 5 | 90 3 | 100 1", ground=ground)
    low = {k: v for k, v in slump.items()}
    beat = [(str(t), plus(low, {"head": f"{float(low.get('head', '0 0 0').split()[0]) + (0.1 if n % 2 else -0.02):.3f} {0.1 * (-1) ** n} 0.06"})) for n, t in enumerate(range(12, 77, 8))]
    add(boss, "dazed", 90, ("0", {}), ("7!", low), *beat, ("90", {}), glow="0 1 | 8 .3 | 30 .15 | 34 .7 | 38 .1 | 60 .2 | 64 .8 | 68 .2 | 90 1", ground=ground)
    end = plus(fallen, {"pos:body": f"0 {sink} 0"})
    add(boss, "death", 110, ("0", {}), ("6", hurt), ("14", slump), ("24", slump), ("34", hurt), ("52", prep), ("62", prep), ("70!", fallen), ("76", {**fallen, "scale:body": "1.03 .95 1.03"}), ("84", fallen), ("110~", end),
        glow="0 3 | 5 .4 | 10 3 | 18 1 | 34 3 | 52 4.5 | 64 5 | 70 1 | 78 .2 | 84 1 | 88 .1 | 96 .6 | 100 0 | 110 0", ground="all" if ground else ground)


# ---------------------------------------------------------------- Vespergong
def wing(up, back=0.0, fold=0.0):
    return {"arm_*": f".45 {back} {0.45 + up:g}", "arm_*_shin": f"0 0 {(1.02 + up * 0.35) * (1 - fold):g}", **{f"finger_*{n}": f"{(-2.6 + 0.33 * n) * (1 - fold):g} 0 0" for n in range(4)}}


V = "vespergong"
WRAP = {"body": "-.35 0 0", "arm_*": "-.6 -.9 -.45", "arm_*_shin": "0 0 .1", "head": ".6 0 0", "neck": ".4 0 0"}
UPRIGHT = plus(wing(0.35), {"body": "-.5 0 0", "head": "-.25 0 0", "jaw": ".55 0 0", "ear_*": "-.2 0 .1", "scale:earout_*": "1.2 1.2 1.1", "scale:stone": "1.3 1.3 1.2"})
BENT = {"body": ".15 0 0", "head": ".35 0 0", "arm_*": "0 0 .2", "arm_*_shin": "0 0 -.2", "ear_*": ".35 0 -.25", "scale:earout_*": ".85 .85 1"}
common(V, BENT, UPRIGHT, {"body": ".4 0 0", "arm_*": "-.2 0 .55", "arm_*_shin": "0 0 -.25", "head": ".5 0 0", "jaw": ".35 0 0", "ear_*": ".6 0 .5"},
       {"body": "-.3 .15 .1", "head": "-.4 .2 0", "arm_*": ".1 0 .3", "jaw": ".5 0 0"},
       plus(wing(-0.1), {"body": "1.0 0 0", "head": "-.5 .3 0", "jaw": ".3 0 0", "hindleg_*": "1.6 0 0", "ear_*": ".5 0 .6"}), WRAP, parts=("head", "ear_*", "jaw"), sink=22)
# Three beats, and with every one the ears open.
SING = plus(BENT, {"head": "-.1 0 0", "jaw": ".1 0 0"})
CALL = {"body": "-.4 0 0", "head": "-.15 0 0", "jaw": ".75 0 0", "arm_*": ".2 0 .25", "arm_*_shin": "0 0 .1", "scale:earout_*": "1.35 1.35 1.2", "scale:earmid_*": "1.15 1.15 1.1", "scale:stone": "1.6 1.6 1.4"}
add(V, "pulse", 84, ("0", {}), ("16", SING), ("22!", CALL), ("28", CALL), ("36", SING), ("40!", CALL), ("46", CALL), ("54", SING), ("58!", CALL), ("66", CALL), ("84", {}),
    glow="0 1 | 16 2 | 22 5 | 32 1 | 40 5 | 50 1 | 58 5 | 70 1 | 84 1")
FLY = lambda up: plus(wing(up), {"body": ".55 0 0", "head": "-.5 0 0", "hindleg_*": "1.3 0 0", "hindleg_*_foot": ".6 0 0", "neck": "-.3 0 0"})
DIVE = plus(wing(-0.05, 0.75, 0.25), {"body": ".95 0 0", "head": "-.8 0 0", "neck": "-.3 0 0", "jaw": ".6 0 0", "hindleg_*": "1.5 0 0", "hindleg_*_foot": ".8 0 0"})
CATCH = plus(wing(0.6, -0.5), {"body": "-.45 0 0", "head": ".1 0 0", "hindleg_*": "-.6 0 0"})
add(V, "swoop", 74, ("0", {}), ("8", plus(BENT, {"body": ".3 0 0"})), ("13!", FLY(-0.7)), ("20", FLY(0.7)), ("26!", FLY(-0.6)), ("31", DIVE), ("46", DIVE), ("52", CATCH), ("58!", {"body": ".2 0 0", "arm_*": "0 0 .3", "arm_*_shin": "0 0 -.3"}), ("74", {}),
    glow="0 1 | 26 3 | 46 3 | 60 1 | 74 1", ground=None)
HIT_R = {"body": "-.1 -.55 .1", "arm_r": "-1.5 -.6 -.2", "arm_r_shin": "-.4 0 .3", "head": "0 .4 0", "jaw": ".4 0 0", "arm_l": ".2 0 .2", **{f"finger_r{n}": f"{-1.4 + .3 * n:g} 0 0" for n in range(4)}}
PULL_R = {"body": "-.25 .6 -.1", "arm_r": "-1.3 .9 .9", "arm_r_shin": "0 0 .7", "head": "0 -.45 0", **{f"finger_r{n}": f"{-2 + .3 * n:g} 0 0" for n in range(4)}}
HIT_L = {k.replace("_r", "_#").replace("_l", "_r").replace("_#", "_l"): v for k, v in HIT_R.items() if k not in ("body", "head")} | {"body": "-.1 .55 -.1", "head": "0 -.4 0"}
PULL_L = {k.replace("_r", "_l"): v for k, v in PULL_R.items() if k not in ("body", "head")} | {"body": "-.25 -.6 .1", "head": "0 .45 0"}
add(V, "slash", 48, ("0", {}), ("11", PULL_R), ("16!", HIT_R), ("19", HIT_R), ("28", PULL_L), ("32!", HIT_L), ("36", HIT_L), ("48", {}), glow="0 1 | 16 2 | 32 2 | 48 1")
add(V, "screech", 110, ("0", {}), ("20", plus(BENT, {"body": ".3 0 0", "head": ".5 0 0"})), ("28!", UPRIGHT), *shake(UPRIGHT, 30, 90, parts=("head", "ear_*", "jaw")), ("110", {}), glow="0 1 | 20 3 | 28 5 | 90 5 | 110 1")
add(V, "echo", 150, ("0", {}), ("14", SING), ("24!", CALL), ("34", CALL), *shake(plus(SING, {"head": "-.2 0 0"}), 42, 130, step=8, parts=("head", "ear_*"), amount=0.09), ("150", {}), glow="0 1 | 14 2 | 24 6 | 36 1.5 | 130 1.5 | 150 1")
add(V, "silent", 96, ("0", {}), ("6", plus(BENT, {"body": ".3 0 0"})), ("12", FLY(-0.4)), ("20", FLY(0.4)), ("28", FLY(-0.2)), ("44", FLY(0.7)), ("54", FLY(0.5)), ("58!", DIVE), ("72", DIVE), ("77!", CATCH), ("84", {"body": ".2 0 0", "arm_*": "0 0 .3", "arm_*_shin": "0 0 -.3"}), ("96", {}), glow="0 1 | 20 0 | 50 0 | 58 4 | 76 3 | 96 1", ground=None)

# ---------------------------------------------------------------- Cindrak
C = "cindrak"
LOW = {"body": ".12 0 0", "head": ".2 0 0", "jaw": "-.1 0 0", "foreleg_*": "0 0 .3", "foreleg_*_shin": "0 0 -.3"}
REAR = {"body": "-.35 0 0", "neck": "-.2 0 0", "head": "-.3 0 0", "jaw": ".7 0 0", "foreleg_*": "0 0 -.25", "foreleg_*_shin": "0 0 .3", "tail0": ".2 0 0", "scale:crown": "1.15 1.2 1.15"}
FLAT = {"body": ".05 0 0", "head": ".3 0 0", "jaw": ".35 0 0", "foreleg_*": "0 0 .5", "foreleg_*_shin": "0 0 -.45", "hindleg_*": "0 0 .5", "hindleg_*_shin": "0 0 -.45", "tail0": "-.15 0 0"}
common(C, LOW, REAR, FLAT, {"body": "-.2 .15 .08", "head": "-.3 .2 .1", "jaw": ".5 0 0"}, plus(FLAT, {"body": ".05 0 .28", "head": ".3 .3 .2", "tail1": "0 .4 0"}), plus(FLAT, {"tail0": "0 .5 0", "tail1": "0 .6 0", "tail2": "0 .5 0", "neck": "0 .5 0"}), parts=("head", "jaw"), sink=16)
INHALE = {"body": "-.18 0 0", "neck": "-.25 0 0", "head": "-.25 0 0", "jaw": ".1 0 0", "scale:neck": "1.15 1.2 1"}
BLOW = lambda yaw: {"body": f".06 {yaw * .3:g} 0", "neck": f".05 {yaw * .35:g} 0", "head": f".1 {yaw * .35:g} 0", "jaw": ".75 0 0"}
add(C, "breath", 76, ("0", {}), ("20", INHALE), ("26!", BLOW(-0.6)), ("56~", BLOW(0.6)), ("76", {}), glow="0 1 | 20 3 | 26 5 | 56 5 | 64 1.5 | 76 1")
add(C, "tail", 48, body="0 0 0 0 | 10 0 -.5 0 | 16 0 -.6 0 | 30^ 0 6.283 0 | 48 0 6.283 0", tail0="0 0 0 0 | 14 0 .5 0 | 20 0 -.3 0 | 30 0 -.3 0 | 48 0 0 0", tail1="0 0 0 0 | 14 0 .4 0 | 20 0 -.2 0 | 30 0 -.2 0 | 48 0 0 0",
    head="0 0 0 0 | 12 .1 .5 0 | 20 0 -.4 0 | 34 0 0 0 | 48 0 0 0", **{"foreleg_*": "0 0 0 0 | 18 0 0 .3 | 32 0 0 .2 | 48 0 0 0", "hindleg_*": "0 0 0 0 | 18 0 0 .3 | 32 0 0 .2 | 48 0 0 0"}, glow="0 1 | 14 2 | 22 4 | 34 1 | 48 1")
UPWARD = plus(REAR, {"neck": "-.45 0 0", "head": "-.6 0 0"})
add(C, "rain", 84, ("0", {}), ("16", LOW), ("24!", UPWARD), *shake(UPWARD, 26, 62, parts=("head", "jaw")), ("84", {}), glow="0 1 | 16 2.5 | 24 5 | 62 4 | 84 1")
RUSH = {"body": ".06 0 0", "head": ".05 0 0", "jaw": ".6 0 0", "foreleg_*": ".3 .6 0", "hindleg_*": ".2 .5 0", "tail0": ".1 0 0"}
add(C, "lunge", 64, ("0", {}), ("14", plus(LOW, {"pos:body": "0 0 6"})), ("24", plus(LOW, {"pos:body": "0 0 8"})), ("27!", RUSH), ("33", plus(RUSH, {"foreleg_*": "0 -.6 0", "hindleg_*": "0 -.4 0"})), ("38", RUSH), ("42!", {"head": ".15 0 0", "jaw": "-.1 0 0", "body": ".1 0 0"}), ("64", {}), glow="0 1 | 24 3 | 42 3 | 64 1")
SWELL = plus(LOW, {"scale:body": "1.08 1.1 1.05"})
add(C, "meltdown", 120, ("0", {}), ("20", LOW), *shake(SWELL, 24, 54, parts=("head", "body"), amount=0.03), ("60!", REAR), *shake(REAR, 63, 96, parts=("head", "jaw")), ("120", {}), glow="0 1 | 20 2 | 54 5 | 60 6 | 96 4 | 120 1")
BLOAT = lambda k: plus(LOW, {"scale:body": f"{1 + .1 * k:g} {1 + .16 * k:g} {1 + .06 * k:g}", "jaw": f"{.4 * k:g} 0 0", "neck": f"{-.25 * k:g} 0 0"})
_pace = lambda n: {"foreleg_*": f"0 {.35 * (-1) ** n:g} 0", "hindleg_*": f"0 {-.3 * (-1) ** n:g} 0"}
add(C, "boil", 140, ("0", {}), ("12", BLOAT(0.2)), *[(str(20 + 8 * n), plus(BLOAT(0.2 + 0.1 * n), _pace(n))) for n in range(8)], ("86", BLOAT(1.2)), ("92!", plus(REAR, {"scale:body": "1.12 1.1 1.1"})), ("104", REAR), ("112", FLAT), ("128", FLAT), ("140", {}), glow="0 1 | 40 3 | 86 7 | 92 8 | 104 1 | 112 .3 | 140 1")
add(C, "slag", 84, ("0", {}), ("14", LOW), *[q for t in (26, 36, 46, 56) for q in ((f"{t - 4}", LOW), (f"{t}!", plus(UPWARD, {"body": "-.42 0 0"})))], ("66", UPWARD), ("84", {}), glow="0 1 | 22 3 | 26 5 | 56 5 | 84 1")

# ---------------------------------------------------------------- Mycelia
M = "mycelia"
SHUT = {"cap": ".1 0 0", "scale:cap": ".82 1.15 .82", "pos:cap": "0 3 0", "pos:body": "0 0 0", "head": ".15 0 0", **{f"root{n}_*": "0 0 -.35" for n in range(4)}, **{f"root{n}_*_shin": "0 0 .3" for n in range(4)}}
WIDE = {"cap": "-.18 0 0", "scale:cap": "1.1 .92 1.1", "pos:cap": "0 -3 0", "body": "-.08 0 0", "head": "-.2 0 0", "jaw": ".3 0 0", "scale:jaw": "1.2 3 1.2", **{f"veil{n}": "-.55 0 0" for n in range(14)}}
SAG = {"cap": ".28 0 .1", "body": ".12 0 0", "head": ".2 0 0", "scale:jaw": "1 2 1", **{f"root{n}_*": "0 0 .3" for n in range(4)}, **{f"root{n}_*_shin": "0 0 -.3" for n in range(4)}}
common(M, SHUT, WIDE, SAG, {"cap": "-.15 0 .2", "body": "0 .2 .1"}, plus(SAG, {"body": "1.15 0 .2", "cap": ".3 0 .2"}), plus(SHUT, {"scale:cap": ".7 1.2 .7", "pos:cap": "0 10 0"}), parts=("cap", "head"), sink=22)
PUFF = plus(WIDE, {"scale:cap": "1.12 .8 1.12"})
add(M, "spores", 72, ("0", {}), ("16", SHUT), ("22!", PUFF), ("28", SHUT), ("34!", PUFF), ("40", SHUT), ("46!", PUFF), ("56", PUFF), ("72", {}), glow="0 1 | 16 2 | 22 4 | 28 1.5 | 34 4 | 40 1.5 | 46 4 | 72 1")
DIG = lambda n: plus({"body": ".2 0 0", "cap": ".12 0 0", "head": "-.1 0 0"}, {"root0_*": "0 -.3 .55", "root0_*_shin": "0 0 -1.0"} if n else {"root0_*": "0 -.2 .8", "root0_*_shin": "0 0 .3"})
add(M, "roots", 72, ("0", {}), ("14", DIG(0)), ("20!", DIG(1)), ("52", DIG(1)), ("72", {}), glow="0 1 | 20 3 | 52 2.5 | 72 1")
add(M, "children", 60, ("0", {}), ("14", SHUT), ("24!", WIDE), ("44", WIDE), ("60", {}), glow="0 1 | 14 2 | 24 5 | 44 2 | 60 1")
add(M, "slam", 54, ("0", {}), ("14", {"body": "-.3 0 0", "cap": "-.25 0 0", "pos:cap": "0 -3 0"}), ("19", {"body": "-.36 0 0", "cap": "-.3 0 0"}), ("24!", {"body": ".55 0 0", "cap": ".55 0 0", "pos:cap": "0 0 -4", "scale:cap": "1.08 .85 1.08"}), ("32", {"body": ".5 0 0", "cap": ".5 0 0"}), ("54", {}), glow="0 1 | 19 2 | 24 3.5 | 54 1")
add(M, "bloom", 110, ("0", {}), ("20", SHUT), *shake(plus(SHUT, {"scale:cap": ".76 1.25 .76"}), 23, 53, parts=("cap",), amount=0.04), ("60!", plus(PUFF, {"scale:cap": "1.25 .75 1.25"})), ("90", WIDE), ("110", {}), glow="0 1 | 20 2 | 53 5 | 60 6 | 90 3 | 110 1")
add(M, "bed", 74, ("0", {}), ("10", SHUT), *[(f"{t}!", DIG(n % 2)) for n, t in enumerate(range(18, 50, 6))], ("58", DIG(1)), ("74", {}), glow="0 1 | 18 2 | 24 4 | 48 3 | 74 1")
add(M, "dream", 80, ("0", {}), ("14", SHUT), ("24!", WIDE), *[(str(34 + 8 * n), plus(WIDE, {"cap": f"-.1 0 {.22 * (-1) ** n:g}", "body": f"0 {.15 * (-1) ** n:g} 0"})) for n in range(4)], ("80", {}), glow="0 1 | 14 .4 | 24 5 | 58 3 | 80 1")

# ---------------------------------------------------------------- Prismara
P = "prismara"
FRONT_UP = {"leg0_*": "0 -.35 .75", "leg0_*_shin": "0 0 -.9"}
CROUCH = {"body": ".05 0 0", **{f"leg{n}_*": "0 0 .3" for n in range(4)}, **{f"leg{n}_*_shin": "0 0 .1" for n in range(4)}, "abdomen": ".1 0 0"}
THREAT = plus(FRONT_UP, {"body": "-.42 0 0", "head": "-.05 0 0", "fang_*": "-.5 0 .3", "palp_*": "-.6 0 0", "abdomen": ".45 0 0", "leg1_*": "0 0 -.1"})
FLOPPED = {**{f"leg{n}_*": "0 0 .55" for n in range(4)}, **{f"leg{n}_*_shin": "0 0 -.45" for n in range(4)}, "head": ".25 0 0", "fang_*": ".3 0 0", "abdomen": "-.25 0 0"}
CURL = {**{f"leg{n}_*": "0 0 .9" for n in range(4)}, **{f"leg{n}_*_shin": "0 0 1.1" for n in range(4)}, "head": ".3 0 0", "abdomen": "-.2 0 0"}
common(P, CROUCH, THREAT, FLOPPED, {"body": "-.15 .2 .1", "head": "-.2 0 0"}, plus(CURL, {"body": "0 0 2.6"}), CURL, parts=("head", "leg0_*"), sink=20)
SPRAY = {"abdomen": "1.1 0 0", "body": "-.05 0 0", "head": ".2 0 0", "scale:abdomen": ".95 .95 1.06"}
add(P, "web", 68, ("0", {}), ("14", plus(CROUCH, {"abdomen": "1.0 0 0"})), ("18!", SPRAY), ("26", plus(SPRAY, {"abdomen": ".95 0 0"})), ("30!", SPRAY), ("38", plus(SPRAY, {"abdomen": ".95 0 0"})), ("42!", SPRAY), ("50", SPRAY), ("68", {}), glow="0 1 | 14 2 | 18 4 | 26 2 | 30 4 | 38 2 | 42 4 | 68 1")
UP_R = {"leg0_r": "-.46 1.3 1.07", "leg0_r_shin": "-.4 0 .73", "body": "-.14 0 .05"}
DN_R = {"leg0_r": "-.95 .92 -1.12", "leg0_r_shin": "-.29 0 1.19", "body": ".06 0 -.05"}
UP_L, DN_L = ({k.replace("_r", "_l"): v for k, v in a.items() if k != "body"} for a in (UP_R, DN_R))
steps = [("0", {}), ("12", plus(UP_R, UP_L))]
for n in range(6):
    t = 18 + n * 6
    steps += [(f"{t}!", plus(DN_R if n % 2 == 0 else UP_R, DN_L if n % 2 else UP_L))]
add(P, "stabs", 66, *steps, ("66", {}), glow="0 1 | 12 2 | 18 3 | 48 3 | 66 1")
add(P, "fan", 54, ("0", {}), ("14", plus(CROUCH, {"abdomen": ".35 0 0"})), ("20", plus(THREAT, {"mirror_*": "-.3 0 .2"})), ("26!", plus(CROUCH, {"body": ".18 0 0", "abdomen": ".9 0 0", "leg0_*": "0 -.5 .1"})), ("36", {"body": ".14 0 0", "abdomen": ".8 0 0"}), ("54", {}), glow="0 1 | 14 2.5 | 24 5 | 30 1.5 | 54 1")
JUMP = {**{f"leg{n}_*": "0 0 -.55" for n in range(4)}, **{f"leg{n}_*_shin": "0 0 -.7" for n in range(4)}, "body": "-.15 0 0"}
add(P, "leap", 66, ("0", {}), ("11", CROUCH), ("16", CROUCH), ("20!", JUMP), ("28", plus(CURL, {"body": ".1 0 0"})), ("34!", JUMP), ("36!", plus(CROUCH, {"scale:body": "1.05 .85 1.05"})), ("44", CROUCH), ("66", {}), glow="0 1 | 16 2 | 36 4 | 66 1", ground="all")
add(P, "mirrors", 140, ("0", {}), ("16", CROUCH), ("24!", THREAT), *shake(plus(THREAT, {"mirror_*": "-.6 0 .5"}), 27, 114, parts=("abdomen", "leg0_*"), amount=0.06), ("140", {}), glow="0 1 | 24 3 | 40 5 | 114 5 | 140 1")
STEP = lambda n: {**{f"leg{i}_r": f"0 {.4 * (-1) ** (n + i):g} -.1" for i in range(4)}, **{f"leg{i}_l": f"0 {.4 * (-1) ** (n + i):g} .1" for i in range(4)}, "body": f"0 0 {.05 * (-1) ** n:g}", "abdomen": ".2 0 0"}
add(P, "rope", 170, ("0", {}), ("8", CROUCH), ("14!", JUMP), *[(str(24 + 6 * n), STEP(n)) for n in range(22)], ("158", CROUCH), ("170", {}), glow="0 1 | 24 3 | 156 3 | 170 1", ground=None)
add(P, "lightnet", 170, ("0", {}), ("10", CROUCH), ("16!", THREAT), *[q for t in (66, 104, 142) for q in ((str(t - 20), plus(CROUCH, {"mirror_*": "-.5 0 .4"})), (f"{t}!", plus(THREAT, {"mirror_*": "-.6 0 .5"})))], ("152", THREAT), ("170", {}), glow="0 1 | 46 2 | 66 6 | 84 2 | 104 6 | 122 2 | 142 7 | 170 1")

# ---------------------------------------------------------------- Ossuron
O = "ossuron"
HOLD = {"body": ".1 0 0", "chest": ".3 0 0", "arm_*": ".3 0 .15", "head": ".2 0 0"}
PROUD = {"chest": "-.42 0 0", "head": "-.35 0 0", "jaw": ".6 0 0", "arm_*": "-.3 0 .9", "elbow_*": "-.6 0 0", "club": ".6 0 0", "leg_*": "0 0 .12"}
OPEN = {"ribs_r": "0 1.5 0", "ribs_l": "0 1.5 0", "scale:heart": "1.35 1.35 1.35"}
KNEEL = plus(OPEN, {"body": ".12 0 0", "chest": ".35 0 0", "leg_l": "-1.35 0 .1", "leg_l_shin": "1.5 0 0", "leg_l_foot": "-.2 0 0", "leg_r": "0.1 0 .1", "leg_r_shin": "1.45 0 0", "leg_r_foot": ".1 0 0", "arm_*": "-.2 0 .1", "head": ".3 0 0", "jaw": ".3 0 0"})
HEAP = plus(OPEN, {"body": "1.45 0 0", "chest": ".1 0 .1", "arm_*": "-1.6 0 .7", "head": "-.3 .4 .2", "jaw": ".5 0 0", "leg_r": ".1 0 .15", "leg_l": ".05 0 .1"})
common(O, HOLD, PROUD, KNEEL, {"body": "0 .2 .06", "chest": "-.3 0 0", "head": "-.3 .2 0", "jaw": ".5 0 0", "arm_*": "0 0 .4"}, HEAP, {k: v for k, v in KNEEL.items() if "ribs" not in k}, parts=("head", "jaw"), sink=14)
OVER = {"body": "0 -.15 0", "chest": "-.35 -.2 0", "arm_r": "-2.9 0 -.1", "elbow_r": "-.5 0 0", "club": "-.2 0 0", "arm_l": "-.6 0 .3", "head": ".1 0 0", "leg_r": ".25 0 0", "leg_l": "-.35 0 0", "leg_l_shin": ".3 0 0"}
SMASH = {"body": ".2 .1 0", "chest": ".75 .1 0", "arm_r": "-1.66 -.17 .59", "elbow_r": ".52 0 0", "club": "1.22 0 0", "arm_l": ".4 0 .4", "head": "-.4 0 0", "leg_l": "-.75 0 0", "leg_l_shin": ".7 0 0", "leg_r": ".45 0 0", "jaw": ".4 0 0"}
add(O, "club", 60, ("0", {}), ("16", OVER), ("22", plus(OVER, {"chest": "-.42 -.25 0"})), ("26!", SMASH), ("29", plus(SMASH, {"chest": ".66 .1 0"})), ("40", SMASH), ("60", {}), glow="0 1 | 22 2 | 26 3 | 60 1")
WIND = {"body": "0 .5 0", "chest": ".1 .7 0", "arm_r": "-.95 -.2 .48", "elbow_r": ".46 0 0", "club": "1.27 0 0", "head": "0 -.8 0", "arm_l": "-.6 0 .2"}
THROUGH = {"body": ".05 -.45 0", "chest": ".2 -.8 0", "arm_r": "-.97 -.11 -.09", "elbow_r": ".53 0 0", "club": "1.22 0 0", "head": "-.1 .8 0", "arm_l": ".5 0 .5", "jaw": ".4 0 0"}
add(O, "sweep", 50, ("0", {}), ("14", WIND), ("19", WIND), ("24!", THROUGH), ("32", THROUGH), ("50", {}), glow="0 1 | 19 2 | 24 3 | 50 1")
KNEE = {"chest": "-.1 0 0", "leg_l": "-1.4 0 .1", "leg_l_shin": "1.2 0 0", "arm_*": "-.3 0 .5", "head": ".25 0 0"}
FOOT = {"chest": ".3 0 0", "leg_l": "-.35 0 .1", "leg_l_shin": ".35 0 0", "leg_r": "-.3 0 0", "leg_r_shin": ".55 0 0", "arm_*": ".1 0 .3", "head": "-.1 0 0", "jaw": ".3 0 0"}
swap = lambda a: {(k.replace("_l", "_#").replace("_r", "_l").replace("_#", "_r") if "*" not in k else k): v for k, v in a.items()}
add(O, "stomp", 70, ("0", {}), ("15", KNEE), ("20!", FOOT), ("26", FOOT), ("37", swap(KNEE)), ("42!", swap(FOOT)), ("50", swap(FOOT)), ("70", {}), glow="0 1 | 20 3 | 30 1 | 42 3 | 70 1")
PICK = {"body": ".15 0 0", "chest": ".5 .3 0", "arm_l": "-.3 0 0", "elbow_l": "-.3 0 0", "head": "-.2 0 0"}
AIM = {"chest": "-.3 -.5 0", "arm_l": "-2.7 0 .3", "elbow_l": "-.9 0 0", "head": "0 .4 0", "arm_r": "-.5 0 .3"}
HURL = {"chest": ".45 .45 0", "arm_l": "-1.1 0 -.2", "elbow_l": ".3 0 0", "head": "-.3 -.4 0", "jaw": ".4 0 0", "leg_r": "-.3 0 0", "leg_l": ".2 0 0"}
add(O, "throw", 58, ("0", {}), ("9", PICK), ("20", AIM), ("25!", HURL), ("34", HURL), ("58", {}), glow="0 1 | 20 2 | 26 3 | 58 1")
BEAT = plus(OPEN, {"chest": "-.4 0 0", "arm_*": "-.2 0 1.0", "elbow_*": "-.4 0 0", "head": "-.4 0 0", "jaw": ".5 0 0"})
PUMP = plus(BEAT, {"scale:heart": "2 2 2", "chest": "-.5 0 0"})
add(O, "heart", 140, ("0", {}), ("20", HOLD), ("28!", BEAT), *[q for t in (40, 62, 84, 106) for q in ((str(t - 5), BEAT), (f"{t}!", PUMP), (f"{t + 6}", BEAT))], ("120", BEAT), ("140", {}),
    glow="0 1 | 28 3 | 36 2 | 40 6 | 48 2 | 62 6 | 70 2 | 84 6 | 92 2 | 106 6 | 120 2 | 140 1")
REACHDOWN = plus(PICK, {"chest": ".6 .4 0", "arm_l": "-.6 0 .1"})
LIFTED = {"chest": "-.3 -.2 0", "arm_l": "-2.3 0 .5", "elbow_l": "-.5 0 0", "head": "-.2 .4 0", "jaw": ".5 0 0", "arm_r": "-.3 0 .4"}
SWUNG = {"body": ".12 -.1 0", "chest": ".6 .3 0", "arm_l": "-1.5 .1 -.4", "elbow_l": ".4 0 0", "head": "-.3 -.2 0", "arm_r": ".4 0 .4", "leg_r": "-.5 0 0", "leg_r_shin": ".5 0 0", "leg_l": ".35 0 0"}
add(O, "newarm", 76, ("0", {}), ("16", REACHDOWN), ("20!", REACHDOWN), ("30", LIFTED), ("42", plus(LIFTED, {"chest": "-.4 -.3 0"})), ("48!", SWUNG), ("58", SWUNG), ("76", {}), glow="0 1 | 20 3 | 42 3 | 48 4 | 76 1")
LAIDARM = plus(OPEN, SMASH, {"chest": ".8 .1 0", "head": "-.5 .2 0"})
add(O, "shake", 170, ("0", {}), ("16", OVER), ("24", plus(OVER, {"chest": "-.42 -.25 0"})), ("30!", LAIDARM), ("60", LAIDARM), ("100", LAIDARM), *shake(LAIDARM, 112, 134, step=2, parts=("chest", "arm_r"), amount=0.04), ("142!", plus(PROUD, {"arm_r": "-2.2 0 .6"})), ("152", PROUD), ("170", {}), glow="0 1 | 30 5 | 60 3 | 90 5 | 112 6 | 142 2 | 170 1")

# ---------------------------------------------------------------- Karkathel
K = "karkathel"
LEGS = range(3)
TUCK = {"pos:body": "0 0 0", **{f"leg{n}_*": "0 0 .45" for n in LEGS}, **{f"leg{n}_*_shin": "0 0 .15" for n in LEGS}, "arm_*": "0 -.5 -.1", "claw_*": "0 -.2 0", "eye_*": ".7 0 0"}
CHALLENGE = {"body": "-.2 0 0", "arm_*": "-1.0 .5 .3", "claw_*": "-.2 .3 0", "thumb_*": ".5 0 0", "eye_*": "-.3 0 .2", "leg0_*": "0 0 -.2"}
DOWN = {**{f"leg{n}_*": "0 0 .6" for n in LEGS}, **{f"leg{n}_*_shin": "0 0 -.45" for n in LEGS}, "arm_*": ".5 .4 0", "thumb_*": ".4 0 0", "eye_*": ".9 0 .3", "calm_house": ".12 0 .06"}
common(K, TUCK, CHALLENGE, DOWN, {"body": "-.1 .2 .08", "arm_*": "-.5 .3 0"}, plus(DOWN, {"body": "0 0 .35"}), TUCK, parts=("eye_*", "claw_*"), sink=24)
LIFT = {"body": "-.12 -.3 0", "arm_r": "-1.25 .3 .1", "claw_r": "-.2 .2 0", "thumb_r": ".6 0 0", "arm_l": "0 -.2 0"}
CRUSH = {"body": ".1 .15 0", "arm_r": ".25 -.35 0", "claw_r": ".15 0 0", "thumb_r": "0 0 0", "arm_l": "-.4 .3 0"}
PINCH = {"body": "0 -.25 0", "arm_l": "0 -.55 0", "claw_l": "0 .3 0", "arm_r": "0 .3 0", "pos:arm_l": "0 0 -5"}
add(K, "claw", 54, ("0", {}), ("13", LIFT), ("18", LIFT), ("22!", CRUSH), ("27", CRUSH), ("33", {"body": "0 .3 0", "arm_l": "-.2 .5 0", "claw_l": "0 .5 0", "thumb_l": ".7 0 0"}), ("36!", PINCH), ("40", PINCH), ("54", {}), glow="0 1 | 22 2.5 | 54 1")
SPOUT = lambda y: {"body": f"-.08 {y * .55:g} 0", "head": f"0 {y * .35:g} 0", "mouth_*": "-.6 0 .5", "arm_*": "-.2 .55 0", "eye_*": "-.2 0 .2"}
add(K, "jet", 80, ("0", {}), ("18", plus(TUCK, {"body": "-.15 0 0"})), ("26!", SPOUT(-0.6)), ("60~", SPOUT(0.6)), ("80", {}), glow="0 1 | 18 3 | 26 4 | 60 4 | 80 1")
HIDE = plus(TUCK, {"arm_*": ".1 -.8 .1", **{f"leg{n}_*": "0 0 .15" for n in LEGS}})
add(K, "spin", 90, *[(t, p) for t, p in (("0", {}), ("16", HIDE), ("70", HIDE), ("90", {}))], glow="0 1 | 20 3 | 66 3 | 90 1")
ANIMS[K]["spin"]["parts"].setdefault("body", {})["rot"] = [[0, "", 0, 0, 0], [16, "", 0, -.5, 0], [26, "!", 0, 3.14159, 0], [62, "~", 0, 21.99115, 0], [74, "^", 0, 25.13274, 0], [90, "", 0, 25.13274, 0]]
SQUIRT = {"body": "-.3 0 0", "mouth_*": "-.7 0 .6", "arm_*": "-.3 .5 0", "eye_*": "-.2 0 .1"}
add(K, "bubbles", 64, ("0", {}), ("16", TUCK), *[q for t in (22, 32, 42) for q in ((f"{t}!", SQUIRT), (f"{t + 6}", {"body": "0 0 0", "arm_*": "0 .3 0"}))], ("64", {}), glow="0 1 | 22 3 | 28 1 | 32 3 | 38 1 | 42 3 | 64 1")
DART = {"body": ".08 0 0", "arm_*": "-.2 -.1 .1", "claw_*": "0 -.2 0", "thumb_*": ".7 0 0", "leg0_*": "0 .5 0", "leg2_*": "0 .3 0"}
SNAP = plus(DART, {"thumb_*": "0 0 0", "body": ".2 0 0", "leg0_*": "0 -.3 0"})
add(K, "dash", 48, ("0", {}), ("10", TUCK), ("15!", DART), ("22", plus(DART, {"leg0_*": "0 -.4 0", "leg2_*": "0 -.4 0"})), ("26", DART), ("29!", SNAP), ("34", SNAP), ("48", {}), glow="0 1 | 12 2 | 29 3 | 48 1")
FIRE = plus(TUCK, {"body": ".16 0 0", "calm_house": "-.12 0 0", "eye_*": "-.2 0 .1"})
add(K, "broadside", 110, ("0", {}), ("16", plus(TUCK, {"body": "-.12 0 0"})), *[q for t in (30, 46, 62, 78) for q in ((f"{t}!", FIRE), (f"{t + 8}", plus(TUCK, {"body": "-.08 0 0"})))], ("110", {}), glow="0 1 | 30 4 | 38 1.5 | 46 4 | 54 1.5 | 62 4 | 70 1.5 | 78 5 | 110 1")
RAISE = lambda n: plus(CHALLENGE, {"arm_r": f"-1.5 {.3 + .2 * (-1) ** n:g} .5", "arm_l": f"-1.5 {-.3 + .2 * (-1) ** n:g} -.5"})
add(K, "hightide", 150, ("0", {}), ("12", TUCK), ("22!", CHALLENGE), *[(str(32 + 10 * n), RAISE(n)) for n in range(5)], ("82!", plus(TUCK, {"arm_*": "-.4 -.2 .2"})), ("116", TUCK), ("150", {}), glow="0 1 | 22 3 | 72 5 | 82 6 | 116 3 | 150 1")

# ---------------------------------------------------------------- Hrimgard
H = "hrimgard"
trunk = lambda *v: {f"trunk{n}": f"{x} 0 0" for n, x in enumerate(v)}
BOW = plus({"body": ".08 0 0", "head": ".35 0 0"}, trunk(.3, .1, .1, .1, .1, 0, 0))
TRUMPET = plus({"body": "-.22 0 0", "head": "-.45 0 0", "jaw": ".55 0 0", "ear_*": "0 .7 .3", "foreleg_r": "-.7 0 0", "foreleg_r_shin": ".9 0 0"}, trunk(-1.0, -.45, -.35, -.3, .1, .4, .5))
TIRED = plus({"body": ".1 0 0", "head": ".4 0 0", "foreleg_*": "-.9 0 0", "foreleg_*_shin": "1.6 0 0", "foreleg_*_foot": "-.4 0 0", "jaw": ".3 0 0", "ear_*": "0 -.1 -.1"}, trunk(.2, 0, -.2, -.3, -.3, -.2, 0))
LAID = plus({"body": "0 0 1.35", "head": ".1 .2 .1", "foreleg_*": "-.4 0 0", "hindleg_*": ".3 0 0", "jaw": ".4 0 0"}, trunk(-.3, -.2, 0, 0, .2, .2, .2))
SLEEP = plus({"body": "0 0 0", "head": ".5 0 0", "foreleg_*": "-1.4 0 0", "foreleg_*_shin": "2.6 0 0", "hindleg_*": "-1.4 0 0", "hindleg_*_shin": "2.6 0 0"}, trunk(.2, -.2, -.3, -.4, -.4, -.4, -.3))
common(H, BOW, TRUMPET, TIRED, plus({"body": "-.05 .1 .06", "head": "-.3 .2 .1", "jaw": ".4 0 0"}, trunk(-.5, -.2, 0, 0, 0, 0, 0)), LAID, SLEEP, parts=("head", "ear_*", "trunk4"), sink=34)
RUN = lambda k: plus(BOW, {"head": ".55 0 0", "foreleg_r": f"{-.6 * k} 0 0", "foreleg_l": f"{.6 * k} 0 0", "hindleg_r": f"{.6 * k} 0 0", "hindleg_l": f"{-.6 * k} 0 0", "ear_*": "0 .6 0"}, trunk(-.6, .5, .5, .6, .6, .5, .4))
scrape = lambda x: plus(BOW, {"foreleg_r": f"{x} 0 0", "foreleg_r_shin": ".5 0 0"})
add(H, "charge", 96, ("0", {}), ("8", scrape(-.6)), ("14", scrape(.4)), ("20", scrape(-.6)), ("26", scrape(.4)), *[(str(t), RUN((-1) ** n)) for n, t in enumerate(range(31, 66, 5))], ("72!", plus({"body": "-.12 0 0", "head": "-.3 0 0", "foreleg_*": "-.35 0 0"}, trunk(-.6, -.3, 0, 0, 0, 0, 0))), ("96", {}), glow="0 1 | 28 3.5 | 66 3.5 | 76 1 | 96 1")
SUCK = plus({"body": "-.1 0 0", "head": "-.25 0 0"}, trunk(-.9, -.2, .3, .5, .6, .6, .4))
FROST = lambda y: {**plus({"body": f"0 {y * .2:g} 0", "head": f".05 {y * .4:g} 0", "jaw": ".3 0 0"}, trunk(-.9, -.35, -.2, -.05, .1, .3, .35)), "trunk1": f"-.35 {y * .3:g} 0"}
add(H, "breath", 84, ("0", {}), ("20", SUCK), ("27!", FROST(-0.6)), ("64~", FROST(0.6)), ("84", {}), glow="0 1 | 20 3 | 27 5 | 64 5 | 84 1")
LOWER = plus({"body": ".1 0 0", "head": ".6 .2 0"}, trunk(.2, .3, .3, 0, 0, 0, 0))
TOSS = plus({"body": "-.25 0 0", "head": "-.6 -.1 0", "jaw": ".4 0 0", "foreleg_*": "-.2 0 0"}, trunk(-.7, -.4, -.2, 0, 0, 0, 0))
add(H, "tusks", 52, ("0", {}), ("14", LOWER), ("19", LOWER), ("24!", TOSS), ("31", TOSS), ("52", {}), glow="0 1 | 19 3 | 24 4 | 52 1")
FLING = plus({"body": ".08 0 0", "head": ".15 0 0"}, trunk(-1.2, 0, -.1, -.1, -.1, 0, 0))
BACK = plus({"body": "-.15 0 0", "head": "-.4 0 0"}, trunk(-1.6, -.7, -.5, -.4, -.3, -.2, 0))
add(H, "shards", 76, ("0", {}), ("15", BACK), ("20!", FLING), ("32", BACK), ("40!", FLING), ("52", BACK), ("60!", FLING), ("66", FLING), ("76", {}), glow="0 1 | 15 3 | 20 4 | 32 3 | 40 4 | 52 3 | 60 4 | 76 1")
RAISED = plus({"body": "-.5 0 0", "head": "-.1 0 0", "foreleg_*": "-.9 0 0", "foreleg_*_shin": "1.1 0 0", "hindleg_*": ".5 0 0", "jaw": ".4 0 0"}, trunk(-.8, -.4, -.3, 0, 0, 0, 0))
DROP = plus({"body": ".08 0 0", "head": ".3 0 0", "foreleg_*": "-.1 0 0"}, trunk(.2, 0, 0, 0, 0, 0, 0))
add(H, "stomp", 62, ("0", {}), ("16", RAISED), ("22", RAISED), ("26!", DROP), ("34", DROP), ("62", {}), glow="0 1 | 22 2.5 | 26 3.5 | 62 1")
add(H, "blizzard", 180, ("0", {}), ("16", BOW), ("26!", TRUMPET), *shake(TRUMPET, 28, 124, parts=("head", "ear_*", "trunk4")), ("134", RAISED), ("140!", DROP), ("154", DROP), ("180", {}), glow="0 1 | 26 3 | 124 6 | 140 6 | 154 2 | 180 1")
SKID = plus({"body": ".05 0 0", "head": ".5 0 0", "foreleg_*": "-.55 0 0", "foreleg_*_shin": ".15 0 0", "hindleg_*": "-.35 0 0", "hindleg_*_shin": ".2 0 0", "ear_*": "0 .7 0"}, trunk(-.7, .4, .5, .6, .6, .5, .4))
add(H, "slide", 100, ("0", {}), ("8", scrape(-.6)), ("15", scrape(.4)), ("22", scrape(-.6)), ("29", scrape(.4)), ("36!", RUN(1)), ("41", SKID), *shake(SKID, 44, 74, step=5, parts=("body", "head"), amount=0.05), ("80!", plus({"body": "-.1 .3 0", "head": "-.3 0 0"}, trunk(-.6, -.3, 0, 0, 0, 0, 0))), ("100", {}), glow="0 1 | 30 3.5 | 74 3.5 | 84 1 | 100 1")
add(H, "frost", 70, ("0", {}), ("14", SUCK), ("20", SUCK), ("24!", TRUMPET), *shake(TRUMPET, 27, 50, parts=("head", "ear_*", "trunk4")), ("70", {}), glow="0 1 | 20 3 | 24 6 | 50 5 | 70 1")

# ---------------------------------------------------------------- Nihilex
N = "nihilex"
SHUTEYE = {"lid_up": ".62 0 0", "lid_down": "-.62 0 0"}
STARE = {"lid_up": "-.35 0 0", "lid_down": ".35 0 0", "scale:iris": "1.25 1.25 1.4", "scale:pupil": ".6 .8 1", "palm0_*": "-.6 .3 .5", "palm1_*": "-.6 .3 .4", "head": "-.1 0 0"}
HANG = {"lid_up": ".35 0 0", "lid_down": "-.2 0 0", "pos:body": "0 14 0", "head": ".3 0 .15", "palm0_*": ".6 0 -.2", "palm1_*": ".6 0 -.3", "scale:pupil": "1.8 1.2 1"}
COLLAPSE = plus(SHUTEYE, {"pos:body": "0 16 0", "scale:body": "1 1 1", "head": ".5 0 .3", "palm0_*": "1.2 0 0", "palm1_*": "1.2 0 0"})
common(N, plus(SHUTEYE, {"palm0_*": ".2 -.4 -.3", "palm1_*": ".2 -.4 -.3"}), STARE, HANG, {"head": "-.3 .4 .2", "scale:pupil": ".5 .6 1"}, COLLAPSE, plus(SHUTEYE, {"scale:body": ".06 .06 .06", "pos:body": "0 -10 0"}), parts=("head", "iris"), ground=None)
ANIMS[N]["death"]["parts"]["body"]["scale"] = [[0, "", 1, 1, 1], [70, "", 1, 1, 1], [90, "", 1.12, 1.12, 1.12], [108, "!", .02, .02, .02], [110, "", .02, .02, .02]]
GAZE = lambda y: plus(STARE, {"head": f".22 {y * .75:g} 0", "body": f"0 {y * .25:g} 0", "scale:pupil": ".35 1.1 1"})
add(N, "gaze", 88, ("0", {}), ("20", plus(SHUTEYE, {"head": "-.1 0 0"})), ("30!", GAZE(-0.8)), ("68~", GAZE(0.8)), ("88", {}), glow="0 1 | 20 .5 | 30 6 | 68 5 | 88 1", ground=None)
gone = {"r1": "palm1_r", "l1": "palm1_l", "r0": "palm0_r", "l0": "palm0_l"}
fists = {}
for n, part in enumerate(gone.values()):
    t = 24 + n * 14
    side = -1 if part.endswith("r") else 1
    fists[part] = f"0 0 0 0 | {t - 14} 0 0 0 | {t - 6} -.7 0 .5 | {t} -1.4 0 0 | 84 0 0 0 | 96 0 0 0"
    fists["pos__" + part] = f"0 0 0 0 | {t - 14} 0 0 0 | {t - 5} 0 -14 4 | {t - 1}! 0 -40 -30 | 80 0 -30 0 | 96 0 0 0"
    fists["scale__" + part] = f"0 1 1 1 | {t - 5} 1.25 1.25 1.25 | {t - 1}! .02 .02 .02 | 80 .02 .02 .02 | 96 1 1 1"
add(N, "hands", 96, ("0", {}), ("14", STARE), ("72", STARE), ("96", {}), glow="0 1 | 14 3 | 72 3 | 96 1", ground=None)
for part, text in fists.items():
    anim(N, "_", 96, {part.replace("__", ":"): text}, ground=None)
    for name, channels in ANIMS[N].pop("_")["parts"].items():
        ANIMS[N]["hands"]["parts"].setdefault(name, {}).update(channels)
CROSS = plus(SHUTEYE, {"palm0_*": "-.8 -.9 -.4", "palm1_*": "-.8 -.9 -.4", "scale:ring0": "1.25 1.25 1", "scale:ring1": "1.2 1.2 1", "scale:ring2": "1.15 1.15 1"})
BURST = plus(STARE, {"scale:ring0": ".8 .8 1", "scale:ring1": "1.3 1.3 1", "scale:ring2": "1.5 1.5 1", "palm0_*": "-.3 .8 .9", "palm1_*": "-.3 .8 .9"})
add(N, "gravity", 100, ("0", {}), ("18", CROSS), *shake(CROSS, 21, 54, parts=("head",), amount=0.03), ("62!", BURST), ("70", BURST), ("76", CROSS), ("82!", BURST), ("100", {}), glow="0 1 | 18 2 | 54 5 | 62 6 | 70 2 | 82 6 | 100 1", ground=None)
add(N, "swap", 72, ("0", {}), ("12", STARE), ("26", plus(SHUTEYE, {"palm1_r": "-1.2 .4 .6"})), ("30!", plus(STARE, {"palm1_r": "-1.4 -.3 0"})), ("52", STARE), ("72", {}), glow="0 1 | 26 .3 | 30 6 | 52 2 | 72 1", ground=None)
add(N, "eclipse", 170, ("0", {}), ("20", plus(SHUTEYE, {"pos:body": "0 -14 0"})), ("30!", plus(BURST, {"pos:body": "0 -18 0"})), *shake(plus(BURST, {"pos:body": "0 -18 0"}), 33, 144, parts=("head", "iris")), ("170", {}), glow="0 1 | 20 .2 | 30 6 | 144 6 | 170 1", ground=None)
WIDEEYE = plus(STARE, {"scale:iris": "1.5 1.5 1.6", "scale:pupil": ".3 .3 1", "lid_up": "-.6 0 0", "lid_down": ".6 0 0"})
add(N, "openeye", 110, ("0", {}), ("20", plus(SHUTEYE, {"palm0_*": "-.4 -.6 -.2", "palm1_*": "-.4 -.6 -.2"})), ("34!", WIDEEYE), *shake(WIDEEYE, 38, 88, step=5, parts=("iris",), amount=0.08), ("94", SHUTEYE), ("110", {}), glow="0 1 | 20 .3 | 34 8 | 88 7 | 94 .5 | 110 1", ground=None)
FEEL = lambda n: plus(SHUTEYE, {"palm0_r": f"{-1.1 - .3 * (-1) ** n:g} .2 .2", "palm0_l": f"{-1.1 + .3 * (-1) ** n:g} -.2 -.2", "palm1_*": "-.5 .2 .3", "head": f"0 {.2 * (-1) ** n:g} 0"})
add(N, "closedeye", 170, ("0", {}), ("18", SHUTEYE), *[(str(30 + 14 * n), FEEL(n)) for n in range(10)], ("170", {}), glow="0 1 | 18 0 | 156 .1 | 170 1", ground=None)
