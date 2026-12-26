import os
import json
import time
import subprocess
from concurrent.futures import ProcessPoolExecutor, as_completed
import pymupdf

PDF_PATH = "/home/antigravity/mpsc_papers.pdf"
OUT_ROOT = "/home/antigravity/mpsc_extract/ocr"

# Verified 14 papers (start_page, end_page inclusive of booklet)
PAPERS = [
    ("b_2017",  1,  32),
    ("b_2018", 35,  82),
    ("b_2019", 85, 124),
    ("b_2020", 129, 168),
    ("b_2021", 169, 208),
    ("b_2022", 211, 250),
    ("c_2017", 253, 288),
    ("c_2018", 292, 323),
    ("c_2019", 326, 361),
    ("c_2021", 364, 395),
    ("c_2022", 398, 429),
    ("bc_2023", 432, 471),
    ("b_2024", 474, 513),
    ("c_2024", 516, 555),
]

def ocr_page(args):
    paper_id, pno = args
    out_dir = os.path.join(OUT_ROOT, paper_id)
    out_txt = os.path.join(out_dir, f"p_{pno:03d}.txt")
    if os.path.exists(out_txt) and os.path.getsize(out_txt) > 0:
        return paper_id, pno, "cached"

    doc = pymupdf.open(PDF_PATH)
    page = doc[pno - 1]
    # Trim top/bottom tiny margins slightly to avoid scan edge noise while keeping page header
    rect = page.rect
    clip = pymupdf.Rect(0, rect.height * 0.03, rect.width, rect.height * 0.94)
    pix = page.get_pixmap(dpi=220, colorspace=pymupdf.csGRAY, clip=clip)
    tmp_png = f"/tmp/mpsc_ocr_{paper_id}_{pno}.png"
    pix.save(tmp_png)
    doc.close()

    try:
        env = os.environ.copy()
        env["OMP_THREAD_LIMIT"] = "1"
        raw = subprocess.check_output(
            ["tesseract", tmp_png, "stdout", "-l", "mar+eng", "--psm", "4"],
            env=env,
            stderr=subprocess.DEVNULL,
        ).decode("utf-8", "ignore")
    finally:
        if os.path.exists(tmp_png):
            os.remove(tmp_png)

    os.makedirs(out_dir, exist_ok=True)
    with open(out_txt, "w", encoding="utf-8") as f:
        f.write(raw)
    return paper_id, pno, "ok"

def main():
    t0 = time.time()
    tasks = []
    for pid, start, end in PAPERS:
        os.makedirs(os.path.join(OUT_ROOT, pid), exist_ok=True)
        # Question pages start at cover+2; skip last rough-work/instruction page only if blank
        for pno in range(start + 2, end + 1):
            tasks.append((pid, pno))

    print(f"Total pages to OCR: {len(tasks)}", flush=True)
    done = 0
    errors = 0
    with ProcessPoolExecutor(max_workers=4) as ex:
        futs = {ex.submit(ocr_page, t): t for t in tasks}
        for fut in as_completed(futs):
            done += 1
            try:
                pid, pno, status = fut.result()
            except Exception as e:
                errors += 1
                print(f"ERR {futs[fut]}: {e}", flush=True)
            if done % 40 == 0 or done == len(tasks):
                elapsed = time.time() - t0
                rate = done / elapsed if elapsed > 0 else 0
                print(f"Progress: {done}/{len(tasks)} ({done*100/len(tasks):.1f}%) elapsed={elapsed:.0f}s rate={rate:.2f} p/s errors={errors}", flush=True)

    print(f"ALL OCR DONE in {time.time() - t0:.1f}s, errors={errors}", flush=True)

if __name__ == "__main__":
    main()
