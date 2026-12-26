import json
import os
from collections import Counter
from datetime import datetime, timezone

BANK_PATH = "/home/antigravity/MpscPyqApp/app/src/main/assets/question_bank.json"
EXPL_DIR = "/home/antigravity/mpsc_extract/explanations"
AUDIT_MD = "/home/antigravity/MpscPyqApp/EXTRACTION_AUDIT.md"

ALLOWED_SUBJECTS = {
    "History", "Geography", "Indian Polity", "Economics",
    "General Science", "Mathematics", "Reasoning", "Current Affairs",
    "Marathi", "English"
}

def main():
    with open(BANK_PATH, encoding="utf-8") as f:
        bank = json.load(f)

    merged_expl = {}
    missing_files = []
    for paper in bank["papers"]:
        pid = paper["id"]
        epath = os.path.join(EXPL_DIR, f"{pid}.json")
        if not os.path.exists(epath):
            missing_files.append(pid)
            continue
        with open(epath, encoding="utf-8") as f:
            data = json.load(f)
        merged_expl[pid] = data
        print(f"Loaded {epath}: {len(data)} entries")

    if missing_files:
        raise RuntimeError(f"Missing explanation files: {missing_files}")

    updated_count = 0
    subject_fixes = 0
    still_empty = []

    for q in bank["questions"]:
        pid = q["paperId"]
        qid = q["id"]
        entry = merged_expl.get(pid, {}).get(qid)
        if entry:
            expl = (entry.get("explanation") or "").strip()
            if expl:
                q["explanation"] = expl
                updated_count += 1
            else:
                still_empty.append(qid)
            new_subj = entry.get("subject")
            if new_subj and new_subj in ALLOWED_SUBJECTS and new_subj != q["subject"]:
                q["subject"] = new_subj
                subject_fixes += 1
        else:
            still_empty.append(qid)

    bank["bankVersion"] = 2
    bank["generatedAt"] = datetime.now(timezone.utc).isoformat()

    with open(BANK_PATH, "w", encoding="utf-8") as f:
        json.dump(bank, f, ensure_ascii=False, indent=2)

    size_mb = os.path.getsize(BANK_PATH) / (1024 * 1024)
    subj_counts = Counter(q["subject"] for q in bank["questions"])
    status_counts = Counter(q["verificationStatus"] for q in bank["questions"])

    # Update audit markdown with explanation coverage
    with open(AUDIT_MD, encoding="utf-8") as f:
        md = f.read()
    section = (
        "\n\n## Explanations & Solutions Coverage (Bank v2)\n"
        f"- **Questions with study explanations:** {updated_count} / {len(bank['questions'])}\n"
        f"- **Questions missing explanations:** {len(still_empty)}\n"
        f"- **Subject labels refined:** {subject_fixes}\n"
        "- **Note:** The original PDF contains question papers and official Set A answer keys without printed solutions. "
        "Explanations in `bankVersion: 2` are AI-generated bilingual study solutions aligned to the official MPSC keys; "
        "cancelled (`#`) and unclear/diagram OCR items are honestly noted rather than guessed.\n"
    )
    if "## Explanations & Solutions Coverage" in md:
        md = md.split("## Explanations & Solutions Coverage")[0].rstrip() + section
    else:
        md = md.rstrip() + section
    with open(AUDIT_MD, "w", encoding="utf-8") as f:
        f.write(md)

    print(f"\nMerged {updated_count}/{len(bank['questions'])} explanations (empty={len(still_empty)}, subject_fixes={subject_fixes})")
    print(f"Statuses: {dict(status_counts)}")
    print(f"Subjects: {subj_counts.most_common()}")
    print(f"Saved {BANK_PATH} ({size_mb:.2f} MB, bankVersion={bank['bankVersion']})")
    if still_empty:
        print("First 10 empty:", still_empty[:10])

if __name__ == "__main__":
    main()
