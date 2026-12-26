import fitz
import json
import re
import os

doc = fitz.open("/home/antigravity/mpsc_papers.pdf")

KEY_PAGES = {
    "b_2017": [33, 34],
    "b_2018": [83, 84],
    "b_2019": [125, 126],
    "b_2020": [127, 128],
    "b_2021": [209, 210],
    "b_2022": [251, 252],
    "c_2017": [289, 290],
    "c_2018": [324, 325],
    "c_2019": [362, 363],
    "c_2021": [396, 397],
    "c_2022": [430, 431],
    "bc_2023": [472, 473],
    "b_2024": [514, 515],
    "c_2024": [556, 557],
}

def extract_table_answers(page):
    """
    Uses exact word (x, y) coordinates from MPSC official digital answer keys.
    Each row has either 5 tokens (Q, A, B, C, D) on the left table, or right table.
    """
    words = page.get_text("words")
    # Filter only answer tokens: integers 1..100 or '#' or '*'
    # Group by y-coordinate (rounded to 3px buckets)
    items = []
    for x0, y0, x1, y1, txt, *_ in words:
        t = txt.strip()
        if re.fullmatch(r"\d{1,3}|#|\*|&|\$", t):
            items.append((round(y0, 1), round(x0, 1), t))
    # Split page into left half and right half around midpoint of width
    mid = page.rect.width * 0.49
    results = {}
    for side in ("L", "R"):
        side_items = [it for it in items if (it[1] < mid if side == "L" else it[1] >= mid)]
        # Cluster by y within 6px tolerance
        side_items.sort(key=lambda z: (z[0], z[1]))
        rows = []
        for it in side_items:
            if not rows or abs(it[0] - rows[-1][0][0]) > 6.0:
                rows.append([it])
            else:
                rows[-1].append(it)
        for row in rows:
            row.sort(key=lambda z: z[1])
            vals = [z[2] for z in row]
            if len(vals) >= 2 and vals[0].isdigit():
                qnum = int(vals[0])
                if 1 <= qnum <= 100:
                    ans = vals[1] # Set A is ALWAYS the first column after Q.No!
                    # Double check length == 5 (Q, A, B, C, D) or note anomalies
                    if len(vals) == 5 and ans in ("1", "2", "3", "4", "#", "*"):
                        results[qnum] = ans
                    elif len(vals) == 2 and ans in ("1", "2", "3", "4", "#", "*"):
                        results[qnum] = ans
    return results

all_keys = {}
for pid, pages in KEY_PAGES.items():
    ans_map = {}
    for pno in pages:
        ans_map.update(extract_table_answers(doc[pno - 1]))
    # Convert 1..4 -> A..D, #/* -> CANCELLED
    normalized = {}
    cancelled = []
    missing = []
    for q in range(1, 101):
        v = ans_map.get(q)
        if v in ("1", "2", "3", "4"):
            normalized[str(q)] = {"1": "A", "2": "B", "3": "C", "4": "D"}[v]
        elif v in ("#", "*"):
            normalized[str(q)] = None
            cancelled.append(q)
        else:
            missing.append(q)
    all_keys[pid] = {
        "answers": normalized,
        "cancelled": cancelled,
        "missing": missing,
        "raw_count": len(ans_map)
    }
    print(f"{pid:8s}: found={len(ans_map):3d}/100  cancelled={cancelled}  missing={len(missing)} {missing[:10] if missing else ''}")

os.makedirs("/home/antigravity/mpsc_extract", exist_ok=True)
with open("/home/antigravity/mpsc_extract/answer_keys.json", "w") as f:
    json.dump(all_keys, f, indent=2)

# Render scanned c_2019 key pages and also check b_2018 (had 1155 chars) & c_2021 for visual spot check
os.makedirs("/tmp/mpsc_keys", exist_ok=True)
for pid, pno in [("c2019_p362", 362), ("c2019_p363", 363), ("b2018_p83", 83), ("b2017_p33", 33)]:
    doc[pno - 1].get_pixmap(dpi=150).save(f"/tmp/mpsc_keys/{pid}.png")
print("Saved key images for visual verification.")
