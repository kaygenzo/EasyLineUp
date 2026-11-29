# Writes the demo flavor's data set, app/src/demo/assets/demo.elu: a regular export file, that
# the demo imports on its first launch (SeedDemoData). Edit the tables below and run:
#
#     python3 scripts/demo-data/generate.py
#
# The file can also be edited by hand, or replaced by a real export made in the app. Its dates
# are written as if today was ANCHOR; the app moves them by whole days to the day it imports
# them, so the tournaments stay recent. Ids are UUIDs derived from names: running this again
# without changing anything writes the same file.
import json
import os
import random
import uuid

ANCHOR = 1767225600000  # 2026-01-01T00:00:00Z, AssetDemoDataSource.WRITTEN_FOR
DAY = 24 * 3600 * 1000
HOUR = 3600 * 1000
NAMESPACE = uuid.UUID("6f1d3c2a-9b7e-4f6a-8c3d-2e5b1a0f9d47")

# FieldPosition: id, mask, and its spot on the field (getPositionPercentage).
P, C, B1, B2, B3, SS, LF, CF, RF, DP = 1, 2, 3, 4, 5, 6, 7, 8, 9, 10
SP_LF, SP_LCF, SP_RCF, SP_RF, MID, SUB = 11, 12, 13, 14, 15, 16
MASK = {P: 0x01, C: 0x02, B1: 0x04, B2: 0x08, B3: 0x10, SS: 0x20, LF: 0x40, CF: 0x80,
        RF: 0x100, MID: 0x2000, SP_LF: 0x40, SP_LCF: 0x800, SP_RCF: 0x1000, SP_RF: 0x100}
FIELD = {P: (50, 59), C: (50, 87), B1: (74, 57), B2: (63, 44), B3: (27, 57), SS: (37, 44),
         DP: (0, 100)}
SPOTS = {
    "STANDARD": {LF: (15, 15), CF: (50, 10), RF: (85, 15)},
    "SLOWPITCH": {SP_LF: (14, 20), SP_LCF: (38, 10), SP_RCF: (62, 10), SP_RF: (86, 20)},
    "FIVE_MAN_STANDARD": {LF: (30, 15), RF: (70, 15), MID: (50, 35)},
    "B5_DEFAULT": {B1: (73.8, 11.9), B2: (42.86, 11.9), B3: (11.9, 73.8), SS: (11.9, 42.86),
                   MID: (11.9, 11.9)},
}
# TeamStrategy: id, batters, defense positions (DP/DH apart).
STRATEGIES = {
    "STANDARD": (0, 9, [P, C, B1, B2, B3, SS, LF, CF, RF]),
    "SLOWPITCH": (1, 10, [P, C, B1, B2, B3, SS, SP_LF, SP_LCF, SP_RCF, SP_RF]),
    "B5_DEFAULT": (2, 5, [B1, B2, B3, SS, MID]),
    "FIVE_MAN_STANDARD": (3, 9, [C, P, B1, B2, B3, SS, LF, MID, RF]),
}
BASEBALL, SOFTBALL, BASEBALL_5 = 1, 2, 3
UNLIMITED = 255  # extra_hitters_values' "infinite"
SUBSTITUTE_ORDER = 200  # Constants.SUBSTITUTE_ORDER_VALUE: on the bench, not batting
FLAG_FLEX = 0x01
UNKNOWN, MALE, FEMALE = 0, 1, 2
LEFT, RIGHT, BOTH = 1, 2, 3


def pexels(photo, suffix="jpeg"):
    return ("https://images.pexels.com/photos/%d/pexels-photo-%d.%s"
            "?auto=compress&cs=tinysrgb&dpr=2&w=500" % (photo, photo, suffix))


def mask(*positions):
    value = 0
    for position in positions:
        value |= MASK[position]
    return value


# The roster every team gets a copy of. Every kind of player on purpose: men, women and players
# whose sex isn't given; an email, a phone, both or neither; one position, several, all of them
# or none; a throwing and batting side or not; a photo or not; a license number or not; and two
# players sharing a shirt number (24).
# name, number, license, photo, sex, positions, pitching, batting, email, phone
ALL = mask(P, C, B1, B2, B3, SS, LF, CF, RF, MID, SP_LCF, SP_RCF)
PLAYERS = [
    ("Albert", 90, "2", pexels(428333), MALE, mask(P), RIGHT, RIGHT,
     "albert@example.com", "+33 6 12 34 56 01"),
    ("Bernard", 10, "3", pexels(1681010), MALE, mask(C), RIGHT, RIGHT,
     "bernard@example.com", None),
    ("Chrystel", 24, "4", pexels(774909), FEMALE, mask(B1, P), LEFT, LEFT,
     None, "+33 6 12 34 56 03"),
    ("Damien", 1, "5", pexels(25758, "jpg"), MALE, mask(B2, SS), RIGHT, BOTH,
     None, None),
    ("Estelle", 2, "6", pexels(733872), FEMALE, mask(SS, B2, B3), RIGHT, RIGHT,
     "estelle@example.com", "+33 6 12 34 56 05"),
    ("Fanny", 3, "", pexels(1130626), FEMALE, mask(B3), RIGHT, LEFT,
     "fanny@example.com", None),
    ("Gregoire", 4, "8", pexels(1599980), MALE, mask(LF, CF, RF), LEFT, LEFT,
     None, "+33 6 12 34 56 07"),
    ("Hans", 5, "9", None, MALE, mask(CF, MID), RIGHT, RIGHT,
     None, None),
    ("Ivan", 6, "10", pexels(247885), MALE, mask(RF), BOTH, BOTH,
     "ivan@example.com", "+33 6 12 34 56 09"),
    ("John", 7, "", pexels(1250426), MALE, ALL, RIGHT, RIGHT,
     "john@example.com", None),
    ("Karine", 20, "12", pexels(638700), FEMALE, mask(P, C), LEFT, RIGHT,
     None, "+33 6 12 34 56 11"),
    ("Laurent", 21, "13", None, MALE, 0, 0, 0,
     None, None),
    ("Marine", 22, "14", pexels(1102341), FEMALE, mask(LF, MID), 0, LEFT,
     "marine@example.com", "+33 6 12 34 56 13"),
    ("Nora", 23, "", pexels(1898998), FEMALE, mask(B1), RIGHT, 0,
     "nora@example.com", None),
    ("OBrian", 24, "16", pexels(1139743), MALE, mask(P, RF), RIGHT, RIGHT,
     None, "+33 6 12 34 56 15"),
    ("Pascal", 25, "17", None, MALE, mask(C, B1), RIGHT, RIGHT,
     None, None),
    ("Quentin", 26, "18", pexels(614810), UNKNOWN, mask(SS, MID), LEFT, BOTH,
     "quentin@example.com", "+33 6 12 34 56 17"),
    ("Romain", 27, "", pexels(91227), MALE, 0, 0, 0,
     "romain@example.com", None),
    ("Sandra", 28, "20", pexels(1898957), FEMALE, mask(CF, LF, RF), RIGHT, LEFT,
     None, "+33 6 12 34 56 19"),
    ("Thomas", 29, "21", None, UNKNOWN, mask(B2, B3, MID), 0, RIGHT,
     None, None),
]

BATMAN = "https://cdn.tomsguide.fr/content/uploads/sites/2/2016/10/batman3.jpg"

# Lineups: name, strategy, extra hitters, DH/DP-Flex on, roster (None for the whole team, else
# how many players), event day and hour from the tournament's start, [number overrides],
# "partial" for a defense left half empty, "empty" for a lineup nobody was put in yet.
# Tournaments: name, start day and end day from ANCHOR (None: no dates), address, lineups.
TEAMS = [
    ("DC Univers", SOFTBALL, BATMAN, True, 400, [
        ("Paris Series", -24, -22, "Stade Pershing, Paris", [
            ("Game 1 - Standard", "STANDARD", 0, False, None, 0, 10, []),
            ("Game 2 - DP/Flex", "STANDARD", 3, True, None, 0, 14, []),
            ("Game 3 - 5-man", "FIVE_MAN_STANDARD", 0, False, 16, 1, 9, []),
            ("Game 4 - Slowpitch", "SLOWPITCH", 3, False, None, 1, 13, [("Chrystel", 42)]),
            ("Final - Slowpitch DP/Flex", "SLOWPITCH", UNLIMITED, True, None, 2, 15, []),
        ]),
        ("London Series", 6, 8, "Farnham Park, Slough", [
            ("Day 1 - Unlimited", "STANDARD", UNLIMITED, False, 18, 0, 10, []),
            ("Day 1 - 5-man DP/Flex", "FIVE_MAN_STANDARD", 3, True, None, 0, 15, []),
            ("Day 2 - 5-man unlimited", "FIVE_MAN_STANDARD", UNLIMITED, False, None, 1, 11,
             ["partial"]),
            ("Day 2 - Slowpitch", "SLOWPITCH", 0, False, 14, 1, 16, ["empty"]),
        ]),
    ]),
    ("Gotham Knights", BASEBALL, None, False, 300, [
        ("AllStars Series", -10, -9, "Stade Daniel Hebert, Rouen", [
            ("Opening game", "STANDARD", 0, False, None, 0, 11, []),
            ("Game 2 - DH", "STANDARD", 3, True, None, 0, 15, [("OBrian", 42)]),
            ("Game 3 - 5-man", "FIVE_MAN_STANDARD", UNLIMITED, False, 15, 1, 10, []),
        ]),
        ("Winter Classic", None, None, None, [
            ("Scrimmage - 5-man DH", "FIVE_MAN_STANDARD", 0, True, None, None, None, []),
            ("Scrimmage - 5-man", "FIVE_MAN_STANDARD", 3, False, None, None, None, ["partial"]),
            ("Scrimmage - Unlimited DH", "STANDARD", UNLIMITED, True, 17, None, None, []),
        ]),
    ]),
    ("Metropolis Five", BASEBALL_5, None, False, 200, [
        ("Awesome Tournament", -3, -2, "Gymnase Japy, Paris", [
            ("Pool A", "B5_DEFAULT", 0, False, 8, 0, 10, []),
            ("Pool B", "B5_DEFAULT", 3, False, None, 0, 14, [("Damien", 11)]),
            ("Semi-final", "B5_DEFAULT", UNLIMITED, False, None, 1, 11, []),
        ]),
        ("Urban Cup", 13, 13, None, [
            ("Round 1", "B5_DEFAULT", 3, False, 10, 0, 10, ["partial"]),
            ("Round 2", "B5_DEFAULT", UNLIMITED, False, None, 0, 15, ["empty"]),
            ("Final", "B5_DEFAULT", 0, False, None, 0, 18, []),
        ]),
    ]),
]


def uid(*parts):
    return str(uuid.uuid5(NAMESPACE, "/".join(str(part) for part in parts)))


def spot(strategy, position):
    return SPOTS[strategy].get(position) or FIELD[position]


def lineup_positions(rng, team, team_type, lineup, players):
    """Defense, batting order, DH or DP/Flex and substitutes, as the app itself writes them."""
    name, strategy, extra, designated, _, _, _, _ = lineup
    _, batters, defense = STRATEGIES[strategy]
    options = lineup[7]
    if "empty" in options:
        return []
    if "partial" in options:
        defense = defense[: len(defense) // 2]
    # Players on positions they play, where there are some: like a coach would.
    pool = list(players)
    rng.shuffle(pool)
    fielders = []
    for position in defense:
        fits = [p for p in pool if p[5] & MASK.get(position, 0)] or pool
        player = fits[0]
        pool.remove(player)
        fielders.append((player, position))
    rows = []
    designated_order = batters + extra + 1  # getDesignatedPlayerOrder
    flex = None
    dp = None
    if designated and team_type == BASEBALL:
        # The DH bats for the pitcher, who stays on the field as the "flex".
        flex = next(i for i, (_, position) in enumerate(fielders) if position == P)
    elif designated:
        # The DP bats for any fielder (an outfielder here), who becomes the flex.
        flex = len(fielders) - 1
    if flex is not None:
        dp = pool.pop(0)
    batting = [player for i, (player, _) in enumerate(fielders) if i != flex]
    if dp:
        batting.append(dp)
    rng.shuffle(batting)
    order = {player[0]: i + 1 for i, player in enumerate(batting)}
    for i, (player, position) in enumerate(fielders):
        x, y = spot(strategy, position)
        is_flex = i == flex
        rows.append((player, position, x, y, FLAG_FLEX if is_flex else 0,
                     designated_order if is_flex else order[player[0]]))
    if dp:
        x, y = FIELD[DP]
        rows.append((dp, DP, x, y, 0, order[dp[0]]))
    # Substitutes: as many batting as the extra hitters allow (a few when unlimited), in the
    # batting slots after the starters; the others on the bench.
    batting_subs = min(len(pool), 5 if extra == UNLIMITED else extra)
    for i, player in enumerate(pool):
        slot = len(batting) + i + 1 if i < batting_subs else SUBSTITUTE_ORDER
        rows.append((player, SUB, 0, 0, 0, slot))
    return [{
        "id": uid(team, name, "position", player[0]),
        "playerID": uid(team, "player", player[0]),
        "position": position,
        "x": float(x),
        "y": float(y),
        "flags": flags,
        "order": slot,
    } for player, position, x, y, flags, slot in rows]


def build():
    rng = random.Random(2026)
    teams = []
    for team, team_type, image, main, created_days_ago, tournaments in TEAMS:
        players = [{
            "id": uid(team, "player", name),
            "name": name,
            "image": photo,
            "shirtNumber": number,
            "licenseNumber": license_number,
            "positions": positions,
            "pitching": pitching,
            "batting": batting,
            "email": email,
            "phone": phone,
            "sex": sex,
        } for (name, number, license_number, photo, sex, positions, pitching, batting, email,
               phone) in PLAYERS]
        json_tournaments = []
        for t_name, start_day, end_day, address, lineups in tournaments:
            dated = start_day is not None
            start = ANCHOR + start_day * DAY if dated else 0
            created = (start if dated else ANCHOR) - 20 * DAY
            json_lineups = []
            for lineup in lineups:
                name, strategy, extra, designated, roster_size, day, hour, options = lineup
                roster = PLAYERS if roster_size is None else PLAYERS[:roster_size]
                event = start + day * DAY + hour * HOUR if dated else 0
                made = (event or ANCHOR) - 3 * DAY
                overlays = [{
                    "id": uid(team, name, "number", player),
                    "playerID": uid(team, "player", player),
                    "number": number,
                } for player, number in [o for o in options if isinstance(o, tuple)]]
                json_lineups.append({
                    "id": uid(team, name),
                    "name": name,
                    "eventTime": event,
                    "createdAt": made,
                    "editedAt": made + 2 * HOUR,
                    "mode": 1 if designated else 0,
                    "strategy": STRATEGIES[strategy][0],
                    "extraHitters": extra,
                    "roster": None if roster_size is None else
                    [uid(team, "player", player[0]) for player in roster],
                    "playerPositions": lineup_positions(rng, team, team_type, lineup, roster),
                    "playerNumberOverlays": overlays,
                })
            json_tournaments.append({
                "id": uid("tournament", t_name),
                "name": t_name,
                "createdAt": created,
                "startTime": start,
                "endTime": ANCHOR + end_day * DAY + 20 * HOUR if dated else 0,
                "address": address,
                "lineups": json_lineups,
            })
        teams.append({
            "id": uid("team", team),
            "name": team,
            "image": image,
            "type": team_type,
            "main": main,
            "createdAt": ANCHOR - created_days_ago * DAY,
            "players": players,
            "tournaments": json_tournaments,
        })
    return {"teams": teams}


def without_nulls(value):
    """A null field is left out, as the app's own export does."""
    if isinstance(value, dict):
        return {k: without_nulls(v) for k, v in value.items() if v is not None}
    if isinstance(value, list):
        return [without_nulls(v) for v in value]
    return value


if __name__ == "__main__":
    root = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
    path = os.path.join(root, "app", "src", "demo", "assets", "demo.elu")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as out:
        json.dump(without_nulls(build()), out, indent=2, ensure_ascii=False)
        out.write("\n")
    print("Wrote " + os.path.relpath(path, root))
