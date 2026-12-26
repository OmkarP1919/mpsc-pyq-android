import os
import re
import json
import hashlib
import unicodedata
from collections import Counter
from datetime import datetime, timezone

OCR_ROOT = "/home/antigravity/mpsc_extract/ocr"
KEYS_PATH = "/home/antigravity/mpsc_extract/answer_keys.json"
OUT_BANK = "/home/antigravity/MpscPyqApp/app/src/main/assets/question_bank.json"
OUT_AUDIT_JSON = "/home/antigravity/mpsc_extract/extraction_audit.json"
OUT_AUDIT_MD = "/home/antigravity/mpsc_extract/extraction_audit.md"

PAPER_META = [
    {
        "id": "mpsc_grpb_2017",
        "key_id": "b_2017",
        "groupType": "GROUP_B",
        "year": 2017,
        "paperCode": "NO9 • Set A",
        "titleEn": "MPSC Subordinate Services (Group B) Pre 2017",
        "titleMr": "महाराष्ट्र दुय्यम सेवा गट-ब (अराजपत्रित) पूर्व परीक्षा 2017",
        "examDate": "16 July 2017",
        "totalQuestions": 100,
        "maxMarks": 100.0,
        "positiveMarks": 1.0,
        "negativeMarks": 0.25,
        "durationMinutes": 60,
        "start_page": 1,
        "end_page": 32,
        "description": "ASO / STI / PSI Combined Preliminary Exam (Set A) — Official Final Answer Key applied."
    },
    {
        "id": "mpsc_grpb_2018",
        "key_id": "b_2018",
        "groupType": "GROUP_B",
        "year": 2018,
        "paperCode": "H11 • Set A",
        "titleEn": "MPSC Subordinate Services (Group B) Pre 2018",
        "titleMr": "महाराष्ट्र दुय्यम सेवा गट-ब (अराजपत्रित) पूर्व परीक्षा 2018",
        "examDate": "13 May 2018",
        "totalQuestions": 100,
        "maxMarks": 100.0,
        "positiveMarks": 1.0,
        "negativeMarks": 0.25,
        "durationMinutes": 60,
        "start_page": 35,
        "end_page": 82,
        "description": "Combined Preliminary Exam Group B (Set A) — Official Final Answer Key applied."
    },
    {
        "id": "mpsc_grpb_2019",
        "key_id": "b_2019",
        "groupType": "GROUP_B",
        "year": 2019,
        "paperCode": "V12 • Set A",
        "titleEn": "MPSC Subordinate Services (Group B) Pre 2019",
        "titleMr": "महाराष्ट्र दुय्यम सेवा गट-ब (अराजपत्रित) पूर्व परीक्षा 2019",
        "examDate": "24 March 2019",
        "totalQuestions": 100,
        "maxMarks": 100.0,
        "positiveMarks": 1.0,
        "negativeMarks": 0.25,
        "durationMinutes": 60,
        "start_page": 85,
        "end_page": 124,
        "description": "Combined Preliminary Exam Group B (Advt. 01/2019, Set A) — Official Final Answer Key applied."
    },
    {
        "id": "mpsc_grpb_2020",
        "key_id": "b_2020",
        "groupType": "GROUP_B",
        "year": 2020,
        "paperCode": "A14 • Set A",
        "titleEn": "MPSC Subordinate Services (Group B) Pre 2020",
        "titleMr": "महाराष्ट्र दुय्यम सेवा गट-ब (अराजपत्रित) पूर्व परीक्षा 2020",
        "examDate": "4 Sept 2021",
        "totalQuestions": 100,
        "maxMarks": 100.0,
        "positiveMarks": 1.0,
        "negativeMarks": 0.25,
        "durationMinutes": 60,
        "start_page": 129,
        "end_page": 168,
        "description": "Combined Preliminary Exam Group B (Advt. 05/2020, held 4 Sept 2021, Set A) — Official Final Answer Key applied."
    },
    {
        "id": "mpsc_grpb_2021",
        "key_id": "b_2021",
        "groupType": "GROUP_B",
        "year": 2021,
        "paperCode": "U14 • Set A",
        "titleEn": "MPSC Subordinate Services (Group B) Pre 2021",
        "titleMr": "महाराष्ट्र दुय्यम सेवा गट-ब (अराजपत्रित) पूर्व परीक्षा 2021",
        "examDate": "26 Feb 2022",
        "totalQuestions": 100,
        "maxMarks": 100.0,
        "positiveMarks": 1.0,
        "negativeMarks": 0.25,
        "durationMinutes": 60,
        "start_page": 169,
        "end_page": 208,
        "description": "Combined Preliminary Exam Group B (Advt. 249/2021, held 26 Feb 2022, Set A) — Official Final Answer Key applied."
    },
    {
        "id": "mpsc_grpb_2022",
        "key_id": "b_2022",
        "groupType": "GROUP_B",
        "year": 2022,
        "paperCode": "A16 • Set A",
        "titleEn": "MPSC Subordinate Services (Group B) Pre 2022",
        "titleMr": "महाराष्ट्र दुय्यम सेवा गट-ब (अराजपत्रित) पूर्व परीक्षा 2022",
        "examDate": "8 Oct 2022",
        "totalQuestions": 100,
        "maxMarks": 100.0,
        "positiveMarks": 1.0,
        "negativeMarks": 0.25,
        "durationMinutes": 60,
        "start_page": 211,
        "end_page": 250,
        "description": "Combined Preliminary Exam Group B (Advt. 053/2022, Set A) — Official Answer Key applied."
    },
    {
        "id": "mpsc_grpc_2017",
        "key_id": "c_2017",
        "groupType": "GROUP_C",
        "year": 2017,
        "paperCode": "B09 • Set A",
        "titleEn": "MPSC Excise Sub-Inspector (Group C) Pre 2017",
        "titleMr": "दुय्यम निरीक्षक राज्य उत्पादन शुल्क, गट-क पूर्व परीक्षा 2017",
        "examDate": "28 May 2017",
        "totalQuestions": 100,
        "maxMarks": 100.0,
        "positiveMarks": 1.0,
        "negativeMarks": 0.25,
        "durationMinutes": 60,
        "start_page": 253,
        "end_page": 288,
        "description": "ESI Group C Preliminary Exam (Set A) — Official Final Answer Key applied."
    },
    {
        "id": "mpsc_grpc_2018",
        "key_id": "c_2018",
        "groupType": "GROUP_C",
        "year": 2018,
        "paperCode": "J11 • Set A",
        "titleEn": "MPSC Group C Services Combined Pre 2018",
        "titleMr": "महाराष्ट्र गट-क सेवा संयुक्त पूर्व परीक्षा 2018",
        "examDate": "10 June 2018",
        "totalQuestions": 100,
        "maxMarks": 100.0,
        "positiveMarks": 1.0,
        "negativeMarks": 0.25,
        "durationMinutes": 60,
        "start_page": 292,
        "end_page": 323,
        "description": "Group C Combined Preliminary Exam (Set A) — Official Final Answer Key applied."
    },
    {
        "id": "mpsc_grpc_2019",
        "key_id": "c_2019",
        "groupType": "GROUP_C",
        "year": 2019,
        "paperCode": "Y12 • Set A",
        "titleEn": "MPSC Group C Services Combined Pre 2019",
        "titleMr": "महाराष्ट्र गट-क सेवा संयुक्त पूर्व परीक्षा 2019",
        "examDate": "16 June 2019",
        "totalQuestions": 100,
        "maxMarks": 100.0,
        "positiveMarks": 1.0,
        "negativeMarks": 0.25,
        "durationMinutes": 60,
        "start_page": 326,
        "end_page": 361,
        "description": "Group C Combined Preliminary Exam (Set A) — Official Final Answer Key applied."
    },
    {
        "id": "mpsc_grpc_2021",
        "key_id": "c_2021",
        "groupType": "GROUP_C",
        "year": 2021,
        "paperCode": "Y14 • Set A",
        "titleEn": "MPSC Group C Services Combined Pre 2021",
        "titleMr": "महाराष्ट्र गट-क सेवा संयुक्त पूर्व परीक्षा 2021",
        "examDate": "3 April 2022",
        "totalQuestions": 100,
        "maxMarks": 100.0,
        "positiveMarks": 1.0,
        "negativeMarks": 0.25,
        "durationMinutes": 60,
        "start_page": 364,
        "end_page": 395,
        "description": "Group C Combined Preliminary Exam (held 3 April 2022, Set A) — Official Final Answer Key applied."
    },
    {
        "id": "mpsc_grpc_2022",
        "key_id": "c_2022",
        "groupType": "GROUP_C",
        "year": 2022,
        "paperCode": "F16 • Set A",
        "titleEn": "MPSC Group C Services Combined Pre 2022",
        "titleMr": "महाराष्ट्र गट-क सेवा संयुक्त पूर्व परीक्षा 2022",
        "examDate": "5 Nov 2022",
        "totalQuestions": 100,
        "maxMarks": 100.0,
        "positiveMarks": 1.0,
        "negativeMarks": 0.25,
        "durationMinutes": 60,
        "start_page": 398,
        "end_page": 429,
        "description": "Group C Combined Preliminary Exam (Advt. 77/2022, Set A) — Official Answer Key applied."
    },
    {
        "id": "mpsc_grpbc_2023",
        "key_id": "bc_2023",
        "groupType": "BOTH",
        "year": 2023,
        "paperCode": "J17 • Set A",
        "titleEn": "MPSC Group B & C Combined Pre 2023",
        "titleMr": "महाराष्ट्र अराजपत्रित गट-ब व गट-क संयुक्त पूर्व परीक्षा 2023",
        "examDate": "30 April 2023",
        "totalQuestions": 100,
        "maxMarks": 100.0,
        "positiveMarks": 1.0,
        "negativeMarks": 0.25,
        "durationMinutes": 60,
        "start_page": 432,
        "end_page": 471,
        "description": "Merged Group B & C Combined Preliminary Exam (Advt. 01/2023, Set A) — Official Answer Key applied."
    },
    {
        "id": "mpsc_grpb_2024",
        "key_id": "b_2024",
        "groupType": "GROUP_B",
        "year": 2024,
        "paperCode": "H19 • Set A",
        "titleEn": "MPSC Group B (Non-Gazetted) Combined Pre 2024",
        "titleMr": "महाराष्ट्र गट-ब (अराजपत्रित) सेवा संयुक्त पूर्व परीक्षा 2024",
        "examDate": "2 Feb 2025",
        "totalQuestions": 100,
        "maxMarks": 100.0,
        "positiveMarks": 1.0,
        "negativeMarks": 0.25,
        "durationMinutes": 60,
        "start_page": 474,
        "end_page": 513,
        "description": "Group B Combined Preliminary Exam (Advt. 048/2024, held 2 Feb 2025, Set A) — Official Answer Key applied."
    },
    {
        "id": "mpsc_grpc_2024",
        "key_id": "c_2024",
        "groupType": "GROUP_C",
        "year": 2024,
        "paperCode": "R19 • Set A",
        "titleEn": "MPSC Group C Services Combined Pre 2024",
        "titleMr": "महाराष्ट्र गट-क सेवा संयुक्त पूर्व परीक्षा 2024",
        "examDate": "1 June 2025",
        "totalQuestions": 100,
        "maxMarks": 100.0,
        "positiveMarks": 1.0,
        "negativeMarks": 0.25,
        "durationMinutes": 60,
        "start_page": 516,
        "end_page": 555,
        "description": "Group C Combined Preliminary Exam (Advt. 049/2024, held 1 June 2025, Set A) — Official Final Answer Key applied."
    },
]

NOISE_LINE_RE = re.compile(
    r"(SPACE FOR ROUGH WORK|कच्च्या कामासाठी जागा|^\s*P\.?T\.?O\.?\s*$|^\s*[A-D]\s+\d{1,2}\s+[A-Z0-9]{2,5}\s*$|^\s*[A-Z0-9]{2,5}\s+\d{1,2}\s+[A-D]\s*$|^\s*ee\s+\d+\s+[A-Z0-9]+\s*$|^\s*सूचना\s*$)",
    re.IGNORECASE,
)

def is_devanagari(ch):
    return "\u0900" <= ch <= "\u097F"

def devanagari_ratio(s):
    letters = [c for c in s if c.isalpha()]
    if not letters:
        return 0.0
    return sum(1 for c in letters if is_devanagari(c)) / len(letters)

def normalize_ocr_markers(text):
    # Clean Devanagari digits in option markers only
    text = text.replace("(१)", "(1)").replace("(२)", "(2)").replace("(३)", "(3)").replace("(४)", "(4)")
    # Common Tesseract mar+eng misreads of option markers at start of line or after spaces
    text = re.sub(r"(?m)^\s*[Qq@]\)\s*", "(1) ", text)
    text = re.sub(r"(?m)^\s*\([lI|!]\)\s*", "(1) ", text)
    text = re.sub(r"(?m)^\s*\(\s*1\s+(?=[^\s\)])", "(1) ", text)
    text = re.sub(r"(?m)^\s*\(\s*2\s+(?=[^\s\)])", "(2) ", text)
    text = re.sub(r"(?m)^\s*\(\s*3\s+(?=[^\s\)])", "(3) ", text)
    text = re.sub(r"(?m)^\s*\(\s*4\s+(?=[^\s\)])", "(4) ", text)
    text = re.sub(r"(?<!\d)\(8\)\s*", "(3) ", text)
    text = re.sub(r"(?m)^\s*\{([1-4])\}", r"(\1)", text)
    text = re.sub(r"(?m)^\s*\(([1-4])\s*\]", r"(\1)", text)
    text = re.sub(r"(?m)^\[([1-4])\)", r"(\1)", text)
    text = re.sub(r"(?<!\d)\(44\)\s*", "(4) ", text)
    text = re.sub(r"(?<!\d)\(83\)\s*", "(3) ", text)
    text = re.sub(r"(?<!\d)\(38\)\s*", "(3) ", text)
    text = re.sub(r"(?<!\d)\(33\)\s*", "(3) ", text)
    text = re.sub(r"(?<!\d)\(22\)\s*", "(2) ", text)
    text = re.sub(r"(?<!\d)\(11\)\s*", "(1) ", text)
    text = re.sub(r"(?m)^\s*\(([1-4])\)\)", r"(\1)", text)
    text = re.sub(r"\s+\([lI]\)\s+", " (1) ", text)
    text = re.sub(r"\s+Q\)\s+", " (1) ", text)
    text = re.sub(r"\s+\(4(?=\s+[A-Za-z\u0900-\u097F])", " (4)", text)
    text = re.sub(r"\s+\(3(?=\s+[A-Za-z\u0900-\u097F])", " (3)", text)
    text = re.sub(r"\s+\(2(?=\s+[A-Za-z\u0900-\u097F])", " (2)", text)
    text = re.sub(r"\s+\(1(?=\s+[A-Za-z\u0900-\u097F])", " (1)", text)
    return text

def clean_page_lines(raw):
    lines = []
    for line in raw.splitlines():
        s = line.strip()
        if not s:
            continue
        if NOISE_LINE_RE.search(s):
            continue
        # Stop if back-cover instructions appear
        if "पुढील सूचना" in s or "INSTRUCTIONS" in s.upper() and "ROUGH" not in s.upper():
            continue
        if re.fullmatch(r"[\|\[\]_\-—=~`'\".,;:]+", s):
            continue
        # Strip stray leading/trailing pipe artifacts from scan borders
        s = re.sub(r"^\|\s*", "", s)
        s = re.sub(r"\s*\|$", "", s)
        if s:
            lines.append(s)
    return lines

def strip_trailing_page_tag(s):
    # Remove stray MPSC page footers/headers like "A 17 H19", "43 22 H19", "A ht 43 22 H19"
    s = re.sub(r"\s+(?:[A-D]\s+)?(?:[A-Za-z]{1,2}\s+)?\d{1,2}\s+\d{1,2}\s+[A-Z0-9]{2,5}\s*$", "", s)
    s = re.sub(r"\s+[A-D]\s+\d{1,2}\s+[A-Z0-9]{2,5}\s*$", "", s)
    s = re.sub(r"\s+[A-Z0-9]{2,5}\s+\d{1,2}\s+[A-D]\s*$", "", s)
    return s.strip()

def extract_options_from_block(block_text):
    """
    Parses a single-language block into (stem, [opt1, opt2, opt3, opt4]).
    Handles both inline '(1) Foo (2) Bar' and multi-line options.
    """
    m1 = re.search(r"(?:^|\s)\(1\)\s*", block_text)
    if not m1:
        return block_text.strip(), None
    stem = block_text[:m1.start()].strip()
    after1 = block_text[m1.end():]

    m2 = re.search(r"(?:^|\s)\(2\)\s*", after1)
    if not m2:
        return stem, None
    opt1 = after1[:m2.start()].strip()
    after2 = after1[m2.end():]

    m3 = re.search(r"(?:^|\s)\(3\)\s*", after2)
    if not m3:
        return stem, None
    opt2 = after2[:m3.start()].strip()
    after3 = after2[m3.end():]

    m4 = re.search(r"(?:^|\s)\(4\)\s*", after3)
    if not m4:
        return stem, None
    opt3 = after3[:m4.start()].strip()
    opt4 = strip_trailing_page_tag(after3[m4.end():].strip())

    # Clean stray leading/trailing pipe artifacts or whitespace
    opts = [
        re.sub(r"\s+", " ", re.sub(r"^\|\s*|\s*\|$", "", o)).strip()
        for o in (opt1, opt2, opt3, opt4)
    ]
    if any(not o for o in opts):
        return stem, None
    return stem, opts

def split_bilingual_question(lines):
    """
    Given all lines belonging to a single question (Marathi first, then English),
    split cleanly into (mr_text, en_text).
    """
    # Join normalized lines
    full_lines = [normalize_ocr_markers(l) for l in lines]
    # Find the FIRST English-only stem line AFTER we've already seen option (4) or Marathi content
    split_idx = None
    seen_opt4 = False
    for idx, line in enumerate(full_lines):
        if "(4)" in line or "4)" in line:
            seen_opt4 = True
            continue
        if seen_opt4:
            # Skip short stray punctuation or Marathi "पर्यायी"
            if len(re.findall(r"[A-Za-z]", line)) >= 10 and devanagari_ratio(line) < 0.15:
                split_idx = idx
                break
            # Also catch English lines with question marks or starting with typical English starters
            if re.match(r"^(Who|What|Which|Where|When|Why|How|Consider|Match|Select|Find|Choose|In |The |A |An |Arrange|Identify|Statement|Assertion|If |Given|Read|From |During|Under|For |How many|How much|Two |Three |Study|Calculate|Solve)", line) and devanagari_ratio(line) < 0.25:
                split_idx = idx
                break

    if split_idx is not None:
        mr_block = "\n".join(full_lines[:split_idx]).strip()
        en_block = "\n".join(full_lines[split_idx:]).strip()
    else:
        mr_block = "\n".join(full_lines).strip()
        en_block = ""

    mr_stem, mr_opts = extract_options_from_block(mr_block)
    en_stem, en_opts = extract_options_from_block(en_block) if en_block else ("", None)

    return mr_stem, mr_opts, en_stem, en_opts

def combine_bilingual(mr_stem, mr_opts, en_stem, en_opts):
    # Clean stray trailing "पर्यायी उत्तरे :" or "Answer options :"
    clean_mr_stem = re.sub(r"\n?\s*पर्यायी उत्तरे\s*:?\s*$", "", mr_stem).strip()
    clean_en_stem = re.sub(r"\n?\s*Answer\s+[Oo]ptions?\s*:?\s*$", "", en_stem).strip()

    has_mr = bool(clean_mr_stem) and mr_opts is not None
    has_en = bool(clean_en_stem) and en_opts is not None

    if has_mr and has_en:
        q_text = f"{clean_mr_stem}\n\n{clean_en_stem}"
        opts = [
            f"{m}\n{e}" if m.lower() != e.lower() else e
            for m, e in zip(mr_opts, en_opts)
        ]
        lang = "bilingual"
        parsed_ok = True
    elif has_en:
        q_text = clean_en_stem
        opts = en_opts
        lang = "en"
        parsed_ok = True
    elif has_mr:
        # Check if Marathi block actually holds mostly English
        lang = "en" if devanagari_ratio(clean_mr_stem) < 0.15 else "mr"
        q_text = clean_mr_stem
        opts = mr_opts
        parsed_ok = True
    else:
        # Fallback: preserve raw text honestly and mark UNCLEAR_OCR
        raw_parts = [p for p in [clean_mr_stem, clean_en_stem] if p]
        q_text = "\n\n".join(raw_parts).strip()
        opts = ["", "", "", ""]
        lang = "bilingual" if (clean_mr_stem and clean_en_stem) else "mr"
        parsed_ok = False

    return q_text, opts, lang, parsed_ok

SUBJECT_KEYWORDS = {
    "Indian Polity": [
        "constitution", "article", "parliament", "lok sabha", "rajya sabha", "president",
        "prime minister", "governor", "supreme court", "high court", "panchayat", "amendment",
        "fundamental right", "directive principle", "election commission", "finance commission",
        "attorney general", "comptroller", "vidhan sabha", "municipal", "bill", "no confidence",
        "राज्यघटना", "कलम", "संसद", "लोकसभा", "राज्यसभा", "राष्ट्रपती", "पंतप्रधान", "राज्यपाल",
        "सर्वोच्च न्यायालय", "उच्च न्यायालय", "पंचायत", "घटनादुरुस्ती", "मूलभूत हक्क", "निवडणूक आयोग",
        "विधिमंडळ", "ग्रामपंचायत", "जिल्हा परिषद", "विधानसभा", "नागरिकत्व", "मंत्रिमंडळ"
    ],
    "History": [
        "1857", "gandhi", "nehru", "tilak", "phule", "ambedkar", "shahu", "savarkar", "agarkar",
        "prarthana samaj", "satyashodhak", "arya samaj", "brahmo", "viceroy", "governor general",
        "british", "revolt", "satyagraha", "quit india", "non-cooperation", "civil disobedience",
        "congress", "maratha", "shivaji", "mughal", "maurya", "gupta", "act, 19", "act 19",
        "act, 18", "morley", "montagu", "rowlatt", "lokhande", "social reform", "newspaper",
        "गांधी", "नेहरू", "टिळक", "फुले", "आंबेडकर", "शाहू", "सावरकर", "आगरकर", "प्रार्थना समाज",
        "सत्यशोधक", "आर्य समाज", "गव्हर्नर जनरल", "ब्रिटिश", "उठाव", "सत्याग्रह", "काँग्रेस",
        "मराठा", "शिवाजी", "पेशवा", "कायदा", "वृत्तपत्र", "संस्था", "समाजसुधारक", "इतिहास"
    ],
    "Geography": [
        "river", "mountain", "plateau", "soil", "forest", "climate", "monsoon", "rainfall",
        "latitude", "longitude", "sahayadri", "sahyadri", "western ghat", "deccan", "tributary",
        "dam", "national park", "sanctuary", "district", "census", "population", "density",
        "coastal", "mineral", "coal", "iron ore", "crop", "irrigation", "earthquake", "volcano",
        "wind", "cyclone", "ocean", "glacier", "desert", "konkan", "vidarbha", "marathwada",
        "नदी", "पर्वत", "पठार", "मृदा", "वने", "हवामान", "मान्सून", "पाऊस", "अक्षांश", "रेखांश",
        "सह्याद्री", "उपनदी", "धरण", "अभयारण्य", "राष्ट्रीय उद्यान", "लोकसंख्या", "घनता", "खनिज",
        "कोळसा", "कोकण", "विदर्भ", "मराठवाडा", "घाट", "किनारपट्टी", "भूकंप", "वायुदाब", "सागर"
    ],
    "Economics": [
        "gdp", "gnp", "inflation", "monetary", "fiscal", "rbi", "reserve bank", "bank", "tax",
        "gst", "budget", "deficit", "poverty", "unemployment", "five year plan", "niti aayog",
        "balance of payment", "export", "import", "wto", "imf", "world bank", "sebi", "nabard",
        "agriculture", "subsidy", "repo rate", "credit", "currency", "demonetis", "economy",
        "economic", "per capita", "national income", "fdi", "disinvestment",
        "अर्थव्यवस्था", "चलनवाढ", "महागाई", "राजकोषीय", "मौद्रिक", "रिझर्व्ह बँक", "बँक",
        "कर", "अर्थसंकल्प", "तूट", "दारिद्र्य", "बेरोजगारी", "पंचवार्षिक", "नीती आयोग",
        "निर्यात", "आयात", "राष्ट्रीय उत्पन्न", "दरडोई", "कर्ज", "अनुदान", "वित्तीय"
    ],
    "General Science": [
        "vitamin", "protein", "enzyme", "hormone", "cell", "dna", "rna", "bacteria", "virus",
        "disease", "blood", "heart", "kidney", "lung", "plant", "photosynthesis", "chlorophyll",
        "acid", "base", "ph ", "atomic", "element", "periodic table", "carbon", "oxygen",
        "hydrogen", "metal", "alloy", "reaction", "force", "velocity", "acceleration", "gravity",
        "light", "mirror", "lens", "sound", "frequency", "electric", "magnetic", "resistance",
        "newton", "joule", "watt", "ohm", "isotope", "radiation", "polymer", "chemical",
        "जीवनसत्व", "प्रथिने", "संप्रेरक", "पेशी", "जीवाणू", "विषाणू", "रोग", "रक्त", "हृदय",
        "आम्ल", "अल्कली", "अणु", "मूलद्रव्य", "आवर्तसारणी", "धातू", "बल", "वेग", "त्वरण",
        "गुरुत्वाकर्षण", "प्रकाश", "भिंग", "आरसा", "ध्वनी", "वारंवारता", "विद्युत", "चुंबक",
        "रासायनिक", "वनस्पती", "प्राणी", "ऊर्जा"
    ],
    "Mathematics": [
        "percentage", "ratio", "proportion", "average", "profit", "loss", "interest",
        "simple interest", "compound interest", "speed", "distance", "work and time",
        "probability", "permutation", "combination", "area", "volume", "perimeter", "cylinder",
        "circle", "triangle", "rectangle", "equation", "polynomial", "lcm", "hcf", "fraction",
        "square root", "cube root", "digit", "sum of", "consecutive",
        "शेकडा", "गुणोत्तर", "सरासरी", "नफा", "तोटा", "व्याज", "चक्रवाढ", "वेग", "अंतर",
        "क्षेत्रफळ", "घनफळ", "परिमिती", "वर्तुळ", "त्रिकोण", "समीकरण", "लसावि", "मसावि", "अपूर्णांक", "वर्गमूळ"
    ],
    "Reasoning": [
        "series", "missing number", "odd one out", "code", "coding", "direction", "north",
        "south", "east", "west", "sitting", "blood relation", "sister", "brother", "father",
        "mother", "grandfather", "mirror image", "dice", "cube", "clock", "calendar", "day of",
        "conclusion", "syllogism", "venn diagram", "analogy", "alphabet", "symbol", "means",
        "sequence", "pattern", "puzzle", "rows of numbers",
        "मालिका", "विसंगत", "दिशा", "उत्तर", "दक्षिण", "पूर्व", "पश्चिम", "नाते", "भाऊ", "बहीण",
        "वडील", "आई", "घड्याळ", "दिनदर्शिका", "निष्कर्ष", "आकृती", "सांकेतिक", "क्रम", "अक्षर"
    ],
    "Current Affairs": [
        "award", "nobel", "padma", "bharat ratna", "olympic", "cricket", "world cup", "summit",
        "g20", "g-20", "brics", "nato", "united nations", "isro", "nasa", "satellite", "mission",
        "exercise", "launch", "appointed", "scheme", "yojana", "festival", "book", "author",
        "film", "index", "report", "rank", "campaign", "portal", "app", "conference", "winner",
        "medal", "tournament", "championship", "covid", "vaccine", "chandrayaan", "aditya",
        "पुरस्कार", "नोबेल", "पद्म", "भारतरत्न", "ऑलिम्पिक", "विश्वचषक", "शिखर परिषद",
        "इस्रो", "उपग्रह", "योजना", "अभियान", "पुस्तक", "लेखक", "निर्देशांक", "अहवाल",
        "पदक", "स्पर्धा", "कोव्हिड", "लस", "नियुक्ती", "महोत्सव", "चित्रपट", "सराव"
    ],
}

def classify_subject(q_text, opts, q_num):
    blob = (q_text + " " + " ".join(opts)).lower()
    scores = {}
    for subj, kws in SUBJECT_KEYWORDS.items():
        s = sum(1 for kw in kws if kw in blob)
        if s > 0:
            scores[subj] = s
    if scores:
        # Tie-breaker: subtle MPSC prelims section position
        best = max(scores.items(), key=lambda kv: kv[1])
        top_score = best[1]
        tied = [k for k, v in scores.items() if v == top_score]
        if len(tied) == 1:
            return best[0]
        # Prefer maths/reasoning in Q86..100
        if q_num >= 85:
            for pref in ("Reasoning", "Mathematics"):
                if pref in tied:
                    return pref
        return best[0]
    # Position fallback strictly only when zero keywords matched
    if q_num >= 86:
        return "Reasoning"
    if q_num <= 15:
        return "History"
    if q_num <= 25:
        return "Indian Polity"
    if q_num <= 40:
        return "Geography"
    if q_num <= 55:
        return "Economics"
    if q_num <= 70:
        return "General Science"
    return "Current Affairs"

def compute_hash(q_text, opts):
    norm = "|".join(
        re.sub(r"\s+", " ", unicodedata.normalize("NFC", s).lower()).strip()
        for s in [q_text] + opts
    )
    return hashlib.sha256(norm.encode("utf-8")).hexdigest()

def parse_paper(meta, keys_info):
    pid = meta["key_id"]
    ocr_dir = os.path.join(OCR_ROOT, pid)
    if not os.path.isdir(ocr_dir):
        print(f"MISSING OCR DIR: {ocr_dir}")
        return []

    pages = sorted(f for f in os.listdir(ocr_dir) if f.endswith(".txt"))
    # Build stream of (page_no, line)
    stream = []
    for fname in pages:
        pno = int(re.search(r"p_(\d+)\.txt", fname).group(1))
        with open(os.path.join(ocr_dir, fname), encoding="utf-8") as f:
            raw = f.read()
        for line in clean_page_lines(raw):
            stream.append((pno, line))

    # Detect question start boundaries 1..100 using GLOBALLY OPTIMAL DP alignment!
    q_blocks = {} # qnum -> (start_page, [lines])
    dev_to_ascii = str.maketrans("०१२३४५६७८९", "0123456789")
    q_start_re = re.compile(r"^(?:[fIil\|•:\.\-,;'\"~\*]\s+)?([0-9०-९]{1,3})\s*[\.\)]\s*(.*)$")

    # Pass 1: collect all candidate starts (stream_idx, pno, num, rest)
    candidates = []
    for idx, (pno, line) in enumerate(stream):
        if re.match(r"^\([1-4]\)", line):
            continue
        m = q_start_re.match(line)
        if m:
            raw_num_str = m.group(1).translate(dev_to_ascii)
            num = int(raw_num_str)
            rest = m.group(2).strip()
            # Filter out bare option/table lines like "3) I I I IV" or single numbers
            if 1 <= num <= 100 and len(rest) >= 4 and not re.match(r"^[IVXivx\s\d\(\)\.]+$", rest):
                candidates.append((idx, pno, num, rest))

    def match_score(raw_num, q):
        if raw_num == q:
            return 100
        # Single-digit OCR confusions: 3<->8, 5<->6, 1<->7, 3<->9, 0<->6, 0<->8, 4<->1
        sr, sq = str(raw_num), str(q)
        if len(sr) == len(sq):
            diffs = [(a, b) for a, b in zip(sr, sq) if a != b]
            if len(diffs) == 1 and set(diffs[0]) in ({"3", "8"}, {"5", "6"}, {"1", "7"}, {"3", "9"}, {"0", "6"}, {"0", "8"}, {"2", "7"}, {"1", "4"}):
                return 35
        return -999999

    # Pass 2: DP[q][c] maximizing alignment score of question q (1..100) with candidate c (0..M-1)
    # State transitions: match (q -> c) strictly increasing in both q and c, skip q (-15), skip c (0).
    M = len(candidates)
    Q = 100
    NEG_INF = -10**9
    # dp[q][c] = best score aligning questions 1..q using a subset of candidates 0..c-1
    dp = [[0] * (M + 1) for _ in range(Q + 1)]
    back = [[0] * (M + 1) for _ in range(Q + 1)] # 1=skip_q, 2=skip_c, 3=match

    for q in range(1, Q + 1):
        dp[q][0] = dp[q - 1][0] - 15
        back[q][0] = 1
    for c in range(1, M + 1):
        dp[0][c] = 0
        back[0][c] = 2

    for q in range(1, Q + 1):
        for c in range(1, M + 1):
            # Option 1: skip q
            best = dp[q - 1][c] - 15
            act = 1
            # Option 2: skip candidate c-1
            if dp[q][c - 1] > best:
                best = dp[q][c - 1]
                act = 2
            # Option 3: match q with candidate c-1
            ms = match_score(candidates[c - 1][2], q)
            if ms > 0:
                val = dp[q - 1][c - 1] + ms
                if val > best:
                    best = val
                    act = 3
            dp[q][c] = best
            back[q][c] = act

    # Backtrack optimal alignment
    aligned_starts = []
    q, c = Q, M
    while q > 0 and c > 0:
        act = back[q][c]
        if act == 3:
            s_idx, pno, _, rest = candidates[c - 1]
            aligned_starts.append((s_idx, pno, q, rest))
            q -= 1
            c -= 1
        elif act == 2:
            c -= 1
        else:
            q -= 1
    aligned_starts.reverse()

    # Slice stream lines between aligned starts
    for k, (s_idx, pno, qnum, rest) in enumerate(aligned_starts):
        end_idx = aligned_starts[k + 1][0] if k + 1 < len(aligned_starts) else len(stream)
        lines = [rest] if rest else []
        for j in range(s_idx + 1, end_idx):
            lines.append(stream[j][1])
        q_blocks[qnum] = (pno, lines)

    questions = []
    ans_map = keys_info["answers"]
    cancelled_set = set(keys_info["cancelled"])

    for qnum in range(1, 101):
        correct_opt = ans_map.get(str(qnum))
        is_cancelled = qnum in cancelled_set

        if qnum not in q_blocks:
            # Missing question in OCR — record transparently? Skip missing or mark placeholder?
            # Never invent questions! Log it cleanly in audit report.
            continue

        src_page, qlines = q_blocks[qnum]
        mr_stem, mr_opts, en_stem, en_opts = split_bilingual_question(qlines)
        q_text, opts, lang, parsed_ok = combine_bilingual(mr_stem, mr_opts, en_stem, en_opts)

        has_merged_next = any(
            ("(1)" in opt and "(2)" in opt and "(3)" in opt) or len(opt) > 280
            for opt in opts
        )
        explanation = ""
        if is_cancelled:
            status = "MISSING_KEY"
            correct_opt = None
            explanation = "Cancelled by MPSC in the official final answer key (#). Excluded from scoring."
        elif correct_opt is None:
            status = "MISSING_KEY"
        elif not parsed_ok or len(q_text) < 8 or any(len(o) == 0 for o in opts) or has_merged_next:
            status = "UNCLEAR_OCR"
        else:
            status = "VERIFIED"

        subject = classify_subject(q_text, opts, qnum)
        questions.append({
            "id": f"{meta['id']}_q{qnum:03d}",
            "paperId": meta["id"],
            "questionNumber": qnum,
            "groupType": meta["groupType"],
            "year": meta["year"],
            "paperName": meta["titleEn"],
            "subject": subject,
            "topic": "",
            "questionText": q_text,
            "optionA": opts[0] if opts[0] else "(See source PDF page)",
            "optionB": opts[1] if opts[1] else "(See source PDF page)",
            "optionC": opts[2] if opts[2] else "(See source PDF page)",
            "optionD": opts[3] if opts[3] else "(See source PDF page)",
            "correctOption": correct_opt,
            "explanation": explanation,
            "sourcePdfPage": src_page,
            "language": lang,
            "verificationStatus": status,
            "difficulty": None,
            "isPublished": True,
        })

    return questions

def main():
    with open(KEYS_PATH, encoding="utf-8") as f:
        all_keys = json.load(f)

    papers_out = []
    all_questions = []
    paper_audits = []
    seen_hashes = {}
    duplicates = []

    for meta in PAPER_META:
        qs = parse_paper(meta, all_keys[meta["key_id"]])
        missing_qs = [n for n in range(1, 101) if n not in {q["questionNumber"] for q in qs}]
        verified_c = sum(1 for q in qs if q["verificationStatus"] == "VERIFIED")
        unclear_c = sum(1 for q in qs if q["verificationStatus"] == "UNCLEAR_OCR")
        missing_key_c = sum(1 for q in qs if q["verificationStatus"] == "MISSING_KEY")

        for q in qs:
            h = compute_hash(q["questionText"], [q["optionA"], q["optionB"], q["optionC"], q["optionD"]])
            if h in seen_hashes:
                duplicates.append((q["id"], seen_hashes[h]))
            else:
                seen_hashes[h] = q["id"]

        papers_out.append({
            "id": meta["id"],
            "groupType": meta["groupType"],
            "year": meta["year"],
            "paperCode": meta["paperCode"],
            "titleEn": meta["titleEn"],
            "titleMr": meta["titleMr"],
            "examDate": meta["examDate"],
            "totalQuestions": len(qs),
            "maxMarks": float(len(qs)),
            "positiveMarks": meta["positiveMarks"],
            "negativeMarks": meta["negativeMarks"],
            "durationMinutes": meta["durationMinutes"],
            "language": "bilingual",
            "sourcePdfName": "mpsc papers.pdf",
            "isPublished": True,
            "description": meta["description"],
        })
        all_questions.extend(qs)

        paper_audits.append({
            "id": meta["id"],
            "title": meta["titleEn"],
            "extracted": len(qs),
            "verified": verified_c,
            "unclear_ocr": unclear_c,
            "cancelled_or_missing_key": missing_key_c,
            "missing_q_numbers": missing_qs,
        })
        print(f"{meta['id']:16s}: extracted={len(qs):3d}/100  verified={verified_c:3d}  unclear={unclear_c:2d}  cancelled/nokey={missing_key_c:2d}  missing={missing_qs[:8]}")

    subject_dist = Counter(q["subject"] for q in all_questions)
    status_dist = Counter(q["verificationStatus"] for q in all_questions)

    bank = {
        "schemaVersion": 1,
        "bankVersion": 1,
        "sourceName": "mpsc papers.pdf (MPSC Group B & C Prelims 2017-2024, Set A)",
        "generatedAt": datetime.now(timezone.utc).isoformat(),
        "papers": papers_out,
        "questions": all_questions,
    }

    os.makedirs(os.path.dirname(OUT_BANK), exist_ok=True)
    with open(OUT_BANK, "w", encoding="utf-8") as f:
        json.dump(bank, f, ensure_ascii=False, indent=2)

    audit = {
        "total_papers": len(papers_out),
        "total_questions": len(all_questions),
        "status_counts": dict(status_dist),
        "subject_counts": dict(subject_dist),
        "duplicate_pairs": duplicates,
        "papers": paper_audits,
    }
    with open(OUT_AUDIT_JSON, "w", encoding="utf-8") as f:
        json.dump(audit, f, ensure_ascii=False, indent=2)

    md_lines = [
        "# MPSC PYQ Extraction Audit Report",
        "",
        f"- **Source PDF:** `mpsc papers.pdf` (557 pages)",
        f"- **Total Papers:** {len(papers_out)}",
        f"- **Total Questions Extracted:** {len(all_questions)} / 1,400",
        f"- **Verified (clean options + official Set A key):** {status_dist['VERIFIED']}",
        f"- **Unclear OCR (flagged for review):** {status_dist['UNCLEAR_OCR']}",
        f"- **MPSC Cancelled / Missing Key (`#`):** {status_dist['MISSING_KEY']}",
        f"- **Exact Duplicate Pairs Detected:** {len(duplicates)}",
        "",
        "## Per-Paper Breakdown",
        "| Paper | Extracted | Verified | Unclear OCR | Cancelled (`#`) | Missing Q# |",
        "|---|---:|---:|---:|---:|---|",
    ]
    for pa in paper_audits:
        miss = ", ".join(map(str, pa["missing_q_numbers"])) if pa["missing_q_numbers"] else "None"
        md_lines.append(f"| {pa['title']} | {pa['extracted']} | {pa['verified']} | {pa['unclear_ocr']} | {pa['cancelled_or_missing_key']} | {miss} |")

    md_lines.extend(["", "## Subject Distribution", "| Subject | Questions |", "|---|---:|"])
    for subj, cnt in subject_dist.most_common():
        md_lines.append(f"| {subj} | {cnt} |")

    with open(OUT_AUDIT_MD, "w", encoding="utf-8") as f:
        f.write("\n".join(md_lines) + "\n")

    size_mb = os.path.getsize(OUT_BANK) / (1024 * 1024)
    print(f"\nWrote {OUT_BANK} ({size_mb:.2f} MB)")
    print(f"Summary: total={len(all_questions)}, verified={status_dist['VERIFIED']}, unclear={status_dist['UNCLEAR_OCR']}, cancelled/nokey={status_dist['MISSING_KEY']}, dupes={len(duplicates)}")

if __name__ == "__main__":
    main()
