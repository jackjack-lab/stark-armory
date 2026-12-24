"""Draws the gadgets, the helper drone, the repeater and the prototype bench."""
import random
from png import art, mix, save

INK = {".": (0, 0, 0, 0), "k": (28, 30, 38, 255), "d": (70, 76, 88, 255), "m": (134, 142, 154, 255), "h": (196, 204, 212, 255),
       "o": (255, 178, 84, 255), "w": (255, 238, 206, 255), "b": (120, 82, 52, 255), "c": (160, 112, 72, 255), "s": (92, 208, 255, 255), "g": (214, 182, 96, 255), "r": (206, 84, 66, 255)}
art("item/pulse_glove.png", """
................ .......kk.kk.... ......kckkckk... ...kk.kckkckck.. ..kcckkckkckck.. ..kcckcccccccck. ...kccccmmmcck.. ....kccmoomcck..
....kcmowwomck.. ....kcmowwomck.. ....kccmoomcck.. .....kccmmcck... .....kbbbbbbk... .....kddddddk... .....kbbbbbbk... ......kkkkkk....""", INK)
art("item/helper_drone.png", """
................ ................ .hhhhh....hhhhh. ...k........k... ...d........d... ...dd.kkkk.dd... ....dkmmmmkd.... ...kkmhhhhmkk...
...kmmkkkkmmk... ...kmkoookkmk... ...kmkowokkmk... ...kdmkkkkmdk... ....kdddddddk... .....kkwwkk..... ......owwo...... .......oo.......""", INK)
art("item/pulse_grenade.png", """
................ .......kk....... ......kggk..k... ......kggkkgk... .....kkddkkgk... ....kmmhhmmkk... ...kmhhmmmmdk... ...kssssssssk...
...kswwsswwsk... ...kssssssssk... ...kmmmmmmddk... ...kdmmmmdddk... ....kdddddkk.... .....kkkkkk..... ................ ................""", INK)
art("item/portable_battery.png", """
................ ....kkk..kkk.... ....kgk..kgk.... ...kkkkkkkkkk... ..kmhhhhhhhhmk.. ..kmkkkkkkkkmk.. ..kmkssssskkmk.. ..kmkswwsskkmk..
..kmkssssskkmk.. ..kmkkkkkkkkmk.. ..kmmmmmmmmmmk.. ..kdorrdddoodk.. ..kddddddddddk.. ..kkkkkkkkkkkk.. ................ ................""", INK)
art("item/scan_glasses.png", """
................ ................ ................ ................ .hkkkkkkkkkkkkh. hmmmmmmmmmmmmmmh hksssssskkssssskk mksswssskkswsssk
.kswsssskkwssssk ..kssssk..kssssk ...kkkk....kkkk. ................ ................ ................ ................ ................""", INK)
EMPTY = {".": (0, 0, 0, 0), "e": (86, 86, 86, 255)}
art("slot/empty_glasses_slot.png", """
................ ................ ................ ................ ................ .eeeeeeeeeeeeee. e.e....ee....e.e ..e....ee....e..
..e....ee....e.. ...eeee..eeee... ................ ................ ................ ................ ................ ................""", EMPTY)


def glasses(x, y):
    """Left the metal, right the lens (see-through, with a band of light) and the lamps."""
    if x < 16:
        return (*mix((44, 50, 60), (96, 106, 118), max(0, 1 - y / 9) * 0.8 + 0.2 * ((x * 7 + y * 3) % 5) / 5), 255)
    if y >= 16:
        return (255, 255, 255, 255)
    return (*mix((150, 200, 214), (255, 255, 255), 1 if (x + y) % 16 in (5, 6, 9) else 0.1), 176 if y in (0, 15) else 132)


save("entity/glasses.png", 32, 32, glasses)


def metal(x, y, base=(104, 112, 124)):
    return (*mix(base, (150, 158, 170), random.Random(x * 57 + y * 131).random() * 0.35), 255)


save("block/energy_repeater.png", 16, 16, lambda x, y: (58, 64, 74, 255) if x in (0, 9) and y < 10 or y in (0, 9) and x < 10 else metal(x, y))
for state, light in (("off", (70, 80, 92)), ("on", (120, 226, 255))):
    save(f"block/energy_repeater_core_{state}.png", 16, 16, lambda x, y: (*mix(light, (255, 255, 255) if state == "on" else light, max(0, 1 - max(abs(x - 7.5), abs(y - 7.5)) / 3.5)), 255))


def bench_top(x, y):
    if min(x, y, 15 - x, 15 - y) == 0:
        return metal(x, y, (84, 92, 104))
    if (x in (4, 8, 12) or y in (4, 8, 12)):
        return (58, 102, 132, 255)
    return (255, 194, 106, 255) if (x - 8) ** 2 + (y - 8) ** 2 in (8, 9, 10) else (34, 62, 86, 255)


save("block/prototype_bench_top.png", 16, 16, bench_top)
save("block/prototype_bench_side.png", 16, 16, lambda x, y: (255, 178, 84, 255) if y == 1 and x % 5 == 2 else metal(x, y, (74, 82, 94)))


def drone(x, y):
    if y < 9:
        return metal(x, y, (92, 100, 112)) if y < 6 else ((214, 130, 52, 255) if y == 7 else metal(x, y, (74, 82, 94)))
    if y < 13 and x < 8:
        return (24, 26, 34, 255)
    if y < 13 and x < 16:
        return (255, 236, 200, 255)
    if y < 13:
        return (214, 130, 52, 255)
    return (40, 44, 54, 255) if y < 19 else (190, 200, 210, 255)


save("entity/helper_drone.png", 32, 32, drone)
save("entity/helper_drone_glow.png", 32, 32, lambda x, y: (255, 190, 110, 255) if 10 <= y < 12 and 1 <= x < 4 else (255, 226, 180, 255) if 9 <= y < 13 and 8 <= x < 16 else (0, 0, 0, 255))
