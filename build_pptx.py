#!/usr/bin/env python3
"""
Build PRESENTATION.pptx for the Vote Tally — Java edition.

Run with the C project's existing venv:
    "../Vote Tally Project/.venv/bin/python" build_pptx.py
"""

from pathlib import Path

import matplotlib.pyplot as plt
import matplotlib.patches as patches

from pptx import Presentation
from pptx.dml.color import RGBColor
from pptx.enum.shapes import MSO_SHAPE
from pptx.enum.text import PP_ALIGN
from pptx.util import Inches, Pt

# ---------------------------------------------------------------------
# Palette
# ---------------------------------------------------------------------

NAVY      = "#1a3a6e"
DEEP_NAVY = "#0e2547"
RED       = "#b30000"
GREEN     = "#2e7d32"
ORANGE    = "#c2410c"
LIGHT_BG  = "#f4f6fb"
CARD_BG   = "#eef2f9"
TEXT      = "#111111"
MUTED     = "#555555"
GRAY      = "#888888"
WHITE     = "#ffffff"
ACCENT    = "#5c8eda"


def hexc(h):
    h = h.lstrip("#")
    return RGBColor(int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16))


HERE = Path(__file__).parent
FIG = HERE / "figures"
FIG.mkdir(exist_ok=True)

# ---------------------------------------------------------------------
# Matplotlib defaults
# ---------------------------------------------------------------------

plt.rcParams.update({
    "font.family": "sans-serif",
    "font.sans-serif": ["Helvetica Neue", "Helvetica", "Arial", "DejaVu Sans"],
    "font.size": 13,
    "axes.spines.top": False,
    "axes.spines.right": False,
    "axes.edgecolor": "#888",
    "axes.labelcolor": "#333",
    "xtick.color": "#333",
    "ytick.color": "#333",
})

# ---------------------------------------------------------------------
# Real numbers, harvested from offline benchmark runs of each variant
# (2M ballots, 6 threads, 3 sec sample window)
# ---------------------------------------------------------------------

SYNC_RESULTS = [
    ("threadlocal",  426_145, GREEN),
    ("lock",         327_418, RED),
    ("synchronized", 295_530, RED),
    ("atomic",       186_428, RED),
]

SCHED_RESULTS = [
    ("single\nchunk = 1",    445_896, NAVY),
    ("batch\nchunk = 100",   385_557, NAVY),
    ("bulk\nchunk = 1000",   338_383, NAVY),
]


# ---------------------------------------------------------------------
# Charts
# ---------------------------------------------------------------------

def chart_sync():
    # Two-line x-tick labels: mode name + slowdown factor (or 'baseline').
    ref = SYNC_RESULTS[0][1]
    labels = []
    for i, (name, v, _) in enumerate(SYNC_RESULTS):
        if i == 0:
            labels.append(f"{name}\nbaseline")
        else:
            labels.append(f"{name}\n{ref / v:.2f}x slower")
    bps    = [v for _, v, _ in SYNC_RESULTS]
    colors = [c for _, _, c in SYNC_RESULTS]

    fig, ax = plt.subplots(figsize=(7.4, 4.6), dpi=150)
    ax.bar(labels, bps, color=colors, width=0.55, zorder=2)

    fastest = max(bps)
    for i, v in enumerate(bps):
        ax.text(i, v + fastest * 0.03, f"{v:,.0f}",
                ha="center", va="bottom",
                fontsize=12, fontweight="bold", color=colors[i])

    for tick, color in zip(ax.get_xticklabels(), colors):
        tick.set_color(color)
        tick.set_fontweight("bold")

    ax.set_ylabel("ballots / sec", fontsize=12)
    ax.set_ylim(0, fastest * 1.25)
    ax.grid(axis="y", linestyle=":", color="#dcdcdc", zorder=0)
    plt.tight_layout()
    plt.savefig(FIG / "sync_compare.png", dpi=180, bbox_inches="tight",
                facecolor="white")
    plt.close()


def chart_schedule():
    labels = [name for name, _, _ in SCHED_RESULTS]
    bps    = [v    for _, v, _ in SCHED_RESULTS]
    colors = [c    for _, _, c in SCHED_RESULTS]
    colors = [GREEN, NAVY, ORANGE]   # green = fastest, orange = slowest

    fig, ax = plt.subplots(figsize=(7.0, 4.4), dpi=150)
    ax.bar(labels, bps, color=colors, width=0.5, zorder=2)

    top = max(bps)
    for i, v in enumerate(bps):
        ax.text(i, v + top * 0.02, f"{v:,.0f}",
                ha="center", va="bottom",
                fontsize=12, fontweight="bold", color=colors[i])

    for tick, color in zip(ax.get_xticklabels(), colors):
        tick.set_color(color)
        tick.set_fontweight("bold")

    ax.set_ylabel("ballots / sec", fontsize=12)
    ax.set_ylim(0, top * 1.20)
    ax.set_title("How many ballots a worker pulls per round affects throughput",
                 fontsize=10, color=MUTED, pad=10)
    ax.grid(axis="y", linestyle=":", color="#dcdcdc", zorder=0)
    plt.tight_layout()
    plt.savefig(FIG / "schedule_compare.png", dpi=180, bbox_inches="tight",
                facecolor="white")
    plt.close()


def diagram_hotspot():
    """N threads → 6 candidate counters."""
    fig, ax = plt.subplots(figsize=(9.4, 4.4), dpi=160)
    ax.set_xlim(0, 10)
    ax.set_ylim(0, 6)
    ax.axis("off")

    for i in range(6):
        x = 0.4 + (i // 3) * 1.3
        y = 5.0 - (i % 3) * 1.7
        rect = patches.FancyBboxPatch(
            (x, y), 1.1, 1.3,
            boxstyle="round,pad=0.04",
            facecolor=NAVY, edgecolor="none")
        ax.add_patch(rect)
        ax.text(x + 0.55, y + 0.65, f"T{i+1}",
                ha="center", va="center",
                color="white", fontsize=12, fontweight="bold")

    cand = ["ALICE", "BOB", "CHARLIE", "DANA", "ECHO", "FRANK"]
    cand_x = 7.6
    for j, name in enumerate(cand):
        y = 5.2 - j * 0.85
        rect = patches.FancyBboxPatch(
            (cand_x, y), 2.0, 0.65,
            boxstyle="round,pad=0.04",
            facecolor=RED, edgecolor="none")
        ax.add_patch(rect)
        ax.text(cand_x + 1.0, y + 0.32, name,
                ha="center", va="center",
                color="white", fontsize=11, fontweight="bold")

    arrows = [
        (0, 0, 0), (0, 0, 2), (0, 0, 4),
        (1, 0, 1), (1, 0, 3), (1, 0, 5),
        (2, 0, 0), (3, 1, 2), (3, 1, 4),
        (4, 1, 1), (5, 1, 3), (5, 1, 5),
    ]
    for tid, col, cidx in arrows:
        tx = 0.4 + col * 1.3 + 1.1
        ty = 5.0 - (tid % 3) * 1.7 + 0.65
        cx = cand_x
        cy = 5.2 + 0.32 - cidx * 0.85
        ax.annotate("", xy=(cx, cy), xytext=(tx, ty),
                    arrowprops=dict(arrowstyle="->",
                                    color=GRAY, lw=0.8, alpha=0.55))

    ax.text(2.3, -0.3, "many worker threads", ha="center",
            fontsize=12, color=NAVY, fontweight="bold")
    ax.text(8.6, -0.3, "6 candidate counters", ha="center",
            fontsize=12, color=RED, fontweight="bold")

    plt.savefig(FIG / "hotspot.png", dpi=180,
                bbox_inches="tight", facecolor="white")
    plt.close()


def diagram_architecture():
    """4-stage producer-consumer + REST + React data flow."""
    fig, ax = plt.subplots(figsize=(12, 3.4), dpi=160)
    ax.set_xlim(0, 14)
    ax.set_ylim(0, 3.4)
    ax.axis("off")

    stages = [
        ("PRODUCER",      "reads CSV", NAVY),
        ("QUEUE",         "ArrayBlockingQueue", NAVY),
        ("WORKERS",       "ExecutorService", GREEN),
        ("SHARED STATS",  "AtomicLong / CHM", NAVY),
        ("SPRING REST",   "/api/tally", NAVY),
        ("REACT",         "polls every 500 ms", NAVY),
    ]
    n = len(stages)
    box_w, box_h = 2.0, 1.45
    gap = 0.2
    total = n * box_w + (n - 1) * gap
    start_x = (14 - total) / 2

    for i, (label, sub, color) in enumerate(stages):
        x = start_x + i * (box_w + gap)
        rect = patches.FancyBboxPatch(
            (x, 0.95), box_w, box_h,
            boxstyle="round,pad=0.05",
            facecolor=color, edgecolor="none")
        ax.add_patch(rect)
        ax.text(x + box_w / 2, 0.95 + box_h - 0.4, label,
                ha="center", va="top",
                color="white", fontsize=12, fontweight="bold")
        ax.text(x + box_w / 2, 0.95 + 0.3, sub,
                ha="center", va="bottom",
                color="white", fontsize=9)
        if i < n - 1:
            arrow_x = x + box_w + 0.02
            ax.annotate(
                "", xy=(arrow_x + gap - 0.04, 1.65),
                xytext=(arrow_x, 1.65),
                arrowprops=dict(arrowstyle="->", color="#666", lw=2))

    ax.text(7, 0.4,
            "POST /api/control flows back: React -> Spring -> PipelineService restart",
            ha="center", va="center",
            fontsize=10, color=MUTED, style="italic")

    plt.savefig(FIG / "architecture.png", dpi=180,
                bbox_inches="tight", facecolor="white")
    plt.close()


for fn in [chart_sync, chart_schedule, diagram_hotspot, diagram_architecture]:
    fn()
print(f"  built {len(list(FIG.glob('*.png')))} figures in {FIG.name}/")


# ---------------------------------------------------------------------
# Slide helpers
# ---------------------------------------------------------------------

prs = Presentation()
prs.slide_width = Inches(13.333)
prs.slide_height = Inches(7.5)
BLANK = prs.slide_layouts[6]


def add_rect(slide, x, y, w, h, fill, *, line=None, rounded=False,
             corner_radius=None):
    shape_type = (MSO_SHAPE.ROUNDED_RECTANGLE if rounded
                  else MSO_SHAPE.RECTANGLE)
    shape = slide.shapes.add_shape(
        shape_type, Inches(x), Inches(y), Inches(w), Inches(h))
    shape.fill.solid()
    shape.fill.fore_color.rgb = hexc(fill)
    if line is None:
        shape.line.fill.background()
    else:
        shape.line.color.rgb = hexc(line)
        shape.line.width = Pt(0.5)
    shape.shadow.inherit = False
    if rounded and corner_radius is not None:
        shape.adjustments[0] = corner_radius
    return shape


def add_text(slide, x, y, w, h, runs, *, align=PP_ALIGN.LEFT, valign=None):
    box = slide.shapes.add_textbox(Inches(x), Inches(y), Inches(w), Inches(h))
    tf = box.text_frame
    tf.word_wrap = True
    tf.margin_left = Inches(0.04)
    tf.margin_right = Inches(0.04)
    tf.margin_top = Inches(0.02)
    tf.margin_bottom = Inches(0.02)
    if valign:
        tf.vertical_anchor = valign

    if isinstance(runs, str):
        runs = [(runs, {})]

    paragraphs = [[]]
    for item in runs:
        if item == "\n":
            paragraphs.append([])
        else:
            paragraphs[-1].append(item)

    for pi, para_runs in enumerate(paragraphs):
        p = tf.paragraphs[0] if pi == 0 else tf.add_paragraph()
        p.alignment = align
        for text, props in para_runs:
            r = p.add_run()
            r.text = text
            r.font.size = Pt(props.get("size", 16))
            r.font.bold = props.get("bold", False)
            r.font.italic = props.get("italic", False)
            r.font.color.rgb = hexc(props.get("color", TEXT))
            r.font.name = props.get("font", "Calibri")
    return box


def title_bar(slide, title, *, subtitle=None):
    add_rect(slide, 0, 0, 13.333, 1.05, NAVY)
    add_rect(slide, 0, 1.05, 13.333, 0.08, RED)
    add_text(slide, 0.5, 0.2, 12.3, 0.7,
             [(title, {"size": 30, "bold": True, "color": WHITE})])
    if subtitle:
        add_text(slide, 0.5, 0.78, 12.3, 0.32,
                 [(subtitle, {"size": 13, "italic": True, "color": "#cfe1ff"})])


def page_number(slide, n, total):
    add_text(slide, 12.6, 7.15, 0.7, 0.3,
             [(f"{n} / {total}", {"size": 9, "color": MUTED})],
             align=PP_ALIGN.RIGHT)


def new_slide():
    return prs.slides.add_slide(BLANK)


TOTAL = 13

# ---------------------------------------------------------------------
# Slide 1 — Title
# ---------------------------------------------------------------------

s = new_slide()
add_rect(s, 0, 0, 13.333, 7.5, DEEP_NAVY)
add_rect(s, 0, 5.7, 13.333, 0.1, RED)

add_text(s, 0.9, 2.1, 11.5, 1.5,
         [("Election Night,", {"size": 60, "bold": True, "color": WHITE}),
          "\n",
          ("Live.", {"size": 60, "bold": True, "color": ACCENT})])
add_text(s, 0.9, 4.1, 11.5, 0.7,
         [("A vote tally aggregator in Java + Spring Boot + React",
           {"size": 24, "italic": True, "color": "#cfe1ff"})])
add_text(s, 0.9, 5.95, 11.5, 0.35,
         [("[Your Name]   ·   ", {"size": 16, "color": "#cfe1ff"}),
          ("Parallel Programming   ·   Epoka University   ·   May 2026",
           {"size": 14, "color": "#b6c8e3"})])


# ---------------------------------------------------------------------
# Slide 2 — Problem (Scale)
# ---------------------------------------------------------------------

s = new_slide()
title_bar(s, "The Problem: Counting at National Scale")

add_text(s, 0.6, 1.6, 7.0, 5.4, [
    ("On election night, every polling station in the country submits ballot "
     "records to a central counting system.",
     {"size": 18, "color": TEXT}),
    "\n", ("", {"size": 6}),
    "\n",
    ("That system has to produce a live tally:",
     {"size": 18, "color": TEXT}),
    "\n", ("  • who is winning, by how much,", {"size": 17, "color": TEXT}),
    "\n", ("  • turnout by region and by hour,", {"size": 17, "color": TEXT}),
    "\n", ("  • all updated in seconds, not hours.", {"size": 17, "color": TEXT}),
    "\n", ("", {"size": 6}),
    "\n",
    ("Data volume is real. A national election can produce ",
     {"size": 18, "color": TEXT}),
    ("tens of millions of ballots", {"size": 18, "bold": True, "color": NAVY}),
    (" in a few hours.", {"size": 18, "color": TEXT}),
    "\n", ("", {"size": 6}),
    "\n",
    ("One thread cannot keep up. The system ", {"size": 18, "color": TEXT}),
    ("must be parallel", {"size": 18, "bold": True, "color": RED}),
    (".", {"size": 18, "color": TEXT}),
])

add_rect(s, 8.4, 1.8, 4.4, 4.5, CARD_BG, rounded=True, corner_radius=0.05)
add_text(s, 8.4, 2.2, 4.4, 1.0,
         [("up to", {"size": 16, "italic": True, "color": MUTED})],
         align=PP_ALIGN.CENTER)
add_text(s, 8.4, 2.7, 4.4, 1.6,
         [("30M", {"size": 90, "bold": True, "color": NAVY})],
         align=PP_ALIGN.CENTER)
add_text(s, 8.4, 4.5, 4.4, 0.5,
         [("ballots", {"size": 22, "bold": True, "color": NAVY})],
         align=PP_ALIGN.CENTER)
add_text(s, 8.4, 5.05, 4.4, 0.9,
         [("in one national election —\nin a few hours.",
           {"size": 14, "italic": True, "color": MUTED})],
         align=PP_ALIGN.CENTER)
page_number(s, 2, TOTAL)


# ---------------------------------------------------------------------
# Slide 3 — Hot Spot
# ---------------------------------------------------------------------

s = new_slide()
title_bar(s, "The Catch: Many Threads, Few Counters",
          subtitle="Where parallel programming gets interesting.")

add_text(s, 0.6, 1.45, 12.2, 0.8, [
    ("Counting itself is trivial. The interesting question is ",
     {"size": 17, "color": TEXT}),
    ("who is allowed to increment the counters",
     {"size": 17, "bold": True, "color": NAVY}),
    (".", {"size": 17, "color": TEXT}),
])

s.shapes.add_picture(str(FIG / "hotspot.png"),
                     Inches(1.4), Inches(2.4),
                     width=Inches(10.6))

add_rect(s, 0.6, 6.45, 12.2, 0.7, "#fff2f2", rounded=True, corner_radius=0.15)
add_text(s, 0.8, 6.55, 11.8, 0.5, [
    ("With only six candidates, every ballot collides on ",
     {"size": 15, "color": TEXT}),
    ("the same six buckets",
     {"size": 15, "bold": True, "color": RED}),
    (" — the textbook ",
     {"size": 15, "color": TEXT}),
    ("hot-spot contention",
     {"size": 15, "bold": True, "color": RED}),
    (" problem.", {"size": 15, "color": TEXT}),
])
page_number(s, 3, TOTAL)


# ---------------------------------------------------------------------
# Slide 4 — What I Built
# ---------------------------------------------------------------------

s = new_slide()
title_bar(s, "What I Built")

add_text(s, 0.6, 1.5, 7.0, 0.6,
         [("votetally", {"size": 32, "bold": True, "color": NAVY, "font": "Menlo"}),
          ("  — interactive live vote-counting dashboard",
           {"size": 17, "color": TEXT})])

add_text(s, 0.7, 2.45, 7.0, 4.6, [
    ("●  ", {"size": 18, "color": GREEN, "bold": True}),
    ("Producer–consumer streaming pipeline using ",
     {"size": 16, "color": TEXT}),
    ("java.util.concurrent", {"size": 16, "bold": True, "color": NAVY, "font": "Menlo"}),
    "\n",
    ("●  ", {"size": 18, "color": GREEN, "bold": True}),
    ("Four sync strategies", {"size": 16, "bold": True, "color": NAVY}),
    (" — threadlocal, atomic, synchronized, lock",
     {"size": 16, "color": TEXT}),
    "\n",
    ("●  ", {"size": 18, "color": GREEN, "bold": True}),
    ("REST API on ", {"size": 16, "color": TEXT}),
    ("Spring Boot", {"size": 16, "bold": True, "color": NAVY}),
    (" (embedded Tomcat, :8080)",
     {"size": 16, "color": TEXT}),
    "\n",
    ("●  ", {"size": 18, "color": GREEN, "bold": True}),
    ("Live dashboard in ", {"size": 16, "color": TEXT}),
    ("React + Vite + Chart.js", {"size": 16, "bold": True, "color": NAVY}),
    (" (:5173)", {"size": 16, "color": TEXT}),
    "\n",
    ("●  ", {"size": 18, "color": GREEN, "bold": True}),
    ("Synthetic ballot generator (", {"size": 16, "color": TEXT}),
    ("xorshift64", {"size": 16, "color": TEXT, "font": "Menlo"}),
    (", realistic skew)", {"size": 16, "color": TEXT}),
])

add_rect(s, 8.6, 1.7, 4.3, 5.3, CARD_BG, rounded=True, corner_radius=0.05)
add_text(s, 8.8, 1.95, 4.0, 0.4,
         [("STACK", {"size": 11, "bold": True, "color": MUTED})])
add_text(s, 8.8, 2.4, 4.0, 4.5, [
    ("Backend", {"size": 12, "bold": True, "color": MUTED}),
    "\n", ("Java 17, Spring Boot 3", {"size": 15, "color": TEXT}),
    "\n", ("", {"size": 6}),
    "\n", ("Concurrency", {"size": 12, "bold": True, "color": MUTED}),
    "\n", ("java.util.concurrent",
           {"size": 15, "color": TEXT, "font": "Menlo"}),
    "\n", ("", {"size": 6}),
    "\n", ("Frontend", {"size": 12, "bold": True, "color": MUTED}),
    "\n", ("React 18 + Vite + Chart.js",
           {"size": 15, "color": TEXT}),
    "\n", ("", {"size": 6}),
    "\n", ("Build", {"size": 12, "bold": True, "color": MUTED}),
    "\n", ("mvn  +  npm",
           {"size": 15, "color": TEXT, "font": "Menlo"}),
    "\n", ("", {"size": 6}),
    "\n", ("Wire", {"size": 12, "bold": True, "color": MUTED}),
    "\n", ("Vite /api → Spring :8080",
           {"size": 15, "color": TEXT, "font": "Menlo"}),
])
page_number(s, 4, TOTAL)


# ---------------------------------------------------------------------
# Slide 5 — The Data
# ---------------------------------------------------------------------

s = new_slide()
title_bar(s, "The Data — Anatomy of a Ballot")

add_text(s, 0.6, 1.55, 12.2, 0.5,
         [("One CSV line per ballot:",
           {"size": 16, "italic": True, "color": MUTED})])

add_rect(s, 0.6, 2.1, 12.2, 0.95, "#1e1e1e", rounded=True, corner_radius=0.1)
add_text(s, 0.8, 2.32, 12.0, 0.6,
         [("S0042,Tirana,ALICE,2026-05-24T08:13:47",
           {"size": 22, "color": "#e6e6e6", "font": "Menlo"})])

def field_card(x, label, value, desc):
    add_rect(s, x, 3.6, 2.85, 1.8, CARD_BG, rounded=True, corner_radius=0.1)
    add_text(s, x + 0.15, 3.7, 2.55, 0.4,
             [(label, {"size": 11, "bold": True, "color": MUTED})])
    add_text(s, x + 0.15, 4.05, 2.55, 0.5,
             [(value, {"size": 16, "bold": True, "color": NAVY, "font": "Menlo"})])
    add_text(s, x + 0.15, 4.55, 2.55, 0.8,
             [(desc, {"size": 12, "color": TEXT})])

field_card(0.6,  "STATION ID",  "S0042",                  "polling station")
field_card(3.65, "REGION",      "Tirana",                 "city / district")
field_card(6.70, "CANDIDATE",   "ALICE",                  "one of 6 candidates")
field_card(9.75, "TIMESTAMP",   "…T08:13:47",             "→ hour of vote")

add_rect(s, 0.6, 5.7, 12.2, 1.5, "#eef7ee", rounded=True, corner_radius=0.1)
add_text(s, 0.85, 5.85, 11.8, 0.5,
         [("Synthetic generator — realistic election traffic",
           {"size": 14, "bold": True, "color": GREEN})])
add_text(s, 0.85, 6.25, 11.8, 0.95, [
    ("6 candidates (40/30/15/10/3.5/1.5 %)   ·   ",
     {"size": 13, "color": TEXT}),
    ("30 regions (Tirana ~25 %)   ·   5,000 polling stations   ·   ",
     {"size": 13, "color": TEXT}),
    ("morning + evening peaks",
     {"size": 13, "color": TEXT}),
])
page_number(s, 5, TOTAL)


# ---------------------------------------------------------------------
# Slide 6 — Architecture
# ---------------------------------------------------------------------

s = new_slide()
title_bar(s, "Architecture — From CSV to Browser",
          subtitle="Six stages, one hot loop, all in Java.")

s.shapes.add_picture(str(FIG / "architecture.png"),
                     Inches(0.3), Inches(2.0),
                     width=Inches(12.7))

add_rect(s, 0.6, 5.4, 5.95, 1.6, "#fff7ed", rounded=True, corner_radius=0.1)
add_text(s, 0.85, 5.55, 5.5, 0.5,
         [("Backend (Spring Boot)",
           {"size": 14, "bold": True, "color": ORANGE})])
add_text(s, 0.85, 5.95, 5.5, 1.1,
         [("BlockingQueue + ExecutorService + AtomicLong / ConcurrentHashMap. "
           "All four sync modes update the same shared Stats.",
           {"size": 12, "color": TEXT})])

add_rect(s, 6.78, 5.4, 5.95, 1.6, "#eef7ee", rounded=True, corner_radius=0.1)
add_text(s, 7.03, 5.55, 5.5, 0.5,
         [("Frontend (React)",
           {"size": 14, "bold": True, "color": GREEN})])
add_text(s, 7.03, 5.95, 5.5, 1.1,
         [("Polls /api/tally every 500 ms; dropdowns POST to /api/control to "
           "swap the running pipeline in place.",
           {"size": 12, "color": TEXT})])
page_number(s, 6, TOTAL)


# ---------------------------------------------------------------------
# Slide 7 — Four Sync Strategies (Java)
# ---------------------------------------------------------------------

s = new_slide()
title_bar(s, "Four Synchronization Strategies",
          subtitle="All four produce identical tallies — they exist to compare cost.")

def strategy_card(x, y, name, name_color, summary, detail):
    add_rect(s, x, y, 5.95, 2.45, CARD_BG, rounded=True, corner_radius=0.06)
    add_rect(s, x, y, 0.18, 2.45, name_color)
    add_text(s, x + 0.35, y + 0.18, 5.5, 0.5,
             [(name, {"size": 19, "bold": True, "color": name_color, "font": "Menlo"})])
    add_text(s, x + 0.35, y + 0.7, 5.5, 0.45,
             [(summary, {"size": 14, "italic": True, "color": MUTED})])
    add_text(s, x + 0.35, y + 1.2, 5.5, 1.2,
             [(detail, {"size": 13, "color": TEXT})])

strategy_card(
    0.6, 1.45,
    "threadlocal", GREEN,
    "the production baseline — no shared writes",
    "Each worker owns a private Stats; results are merged into the shared "
    "snapshot every 20 000 ballots. Lock-free hot loop.")

strategy_card(
    6.78, 1.45,
    "atomic", ORANGE,
    "AtomicLong + ConcurrentHashMap.merge",
    "Shared Stats, but all updates go through hardware-atomic operations. "
    "Java's lock-free path.")

strategy_card(
    0.6, 4.05,
    "synchronized", RED,
    "the whole update inside a synchronized block",
    "Shared Stats; every record wrapped in synchronized (monitor) { … }. "
    "Java's equivalent of OpenMP critical.")

strategy_card(
    6.78, 4.05,
    "lock", RED,
    "explicit ReentrantLock around the update",
    "Same granularity as synchronized but with the java.util.concurrent.locks "
    "API. Equivalent of omp_lock_t.")
page_number(s, 7, TOTAL)


# ---------------------------------------------------------------------
# Slide 8 — Sync compare chart
# ---------------------------------------------------------------------

s = new_slide()
title_bar(s, "Compare — Sync Strategy Throughput",
          subtitle="Each mode run for 3 s on the same 2M-ballot file, 6 workers.")

s.shapes.add_picture(str(FIG / "sync_compare.png"),
                     Inches(0.4), Inches(1.55),
                     height=Inches(5.55))

add_rect(s, 8.4, 1.7, 4.6, 1.95, "#eef7ee", rounded=True, corner_radius=0.08)
add_text(s, 8.5, 1.85, 4.4, 0.5,
         [("up to", {"size": 14, "italic": True, "color": MUTED})])
add_text(s, 8.5, 2.2, 4.4, 1.0,
         [("2.3×", {"size": 60, "bold": True, "color": GREEN})])
add_text(s, 8.5, 3.0, 4.4, 0.5,
         [("threadlocal vs the rest",
           {"size": 13, "color": TEXT})])

add_text(s, 8.4, 3.85, 4.6, 0.4,
         [("The lesson", {"size": 14, "bold": True, "color": MUTED})])
add_text(s, 8.4, 4.3, 4.6, 2.4, [
    ("Lock-free + private state wins. Among the shared strategies, the ",
     {"size": 13, "color": TEXT}),
    ("mechanism", {"size": 13, "italic": True, "color": TEXT}),
    (" barely matters — synchronized, lock and atomic land in the same band. "
     "The fix is ", {"size": 13, "color": TEXT}),
    ("structural", {"size": 13, "bold": True, "color": NAVY}),
    (": don't share the state.",
     {"size": 13, "color": TEXT}),
])
page_number(s, 8, TOTAL)


# ---------------------------------------------------------------------
# Slide 9 — Schedule compare chart
# ---------------------------------------------------------------------

s = new_slide()
title_bar(s, "Compare — Schedule (Queue Chunk) Throughput",
          subtitle="threadlocal mode, only the worker's bulk-pop chunk size changes.")

s.shapes.add_picture(str(FIG / "schedule_compare.png"),
                     Inches(0.4), Inches(1.55),
                     height=Inches(5.55))

add_rect(s, 8.4, 1.7, 4.6, 1.95, "#fff7ed", rounded=True, corner_radius=0.08)
add_text(s, 8.5, 1.85, 4.4, 0.5,
         [("spread", {"size": 14, "italic": True, "color": MUTED})])
add_text(s, 8.5, 2.2, 4.4, 1.0,
         [("1.3×", {"size": 60, "bold": True, "color": ORANGE})])
add_text(s, 8.5, 3.0, 4.4, 0.5,
         [("across the three chunk sizes",
           {"size": 13, "color": TEXT})])

add_text(s, 8.4, 3.85, 4.6, 0.4,
         [("Why?", {"size": 14, "bold": True, "color": MUTED})])
add_text(s, 8.4, 4.3, 4.6, 2.4, [
    ("Smaller chunks mean ", {"size": 13, "color": TEXT}),
    ("finer-grained work-stealing", {"size": 13, "bold": True, "color": TEXT}),
    (" — workers stay balanced. Larger chunks reduce per-pop lock cost but "
     "let some workers idle while one drains the queue.",
     {"size": 13, "color": TEXT}),
    ("\n\n", {"size": 12}),
    ("Just like OpenMP §5.7: chunk size is a knob, and the right answer "
     "depends on the workload.", {"size": 12, "italic": True, "color": MUTED}),
])
page_number(s, 9, TOTAL)


# ---------------------------------------------------------------------
# Slide 10 — Dashboard tour
# ---------------------------------------------------------------------

s = new_slide()
title_bar(s, "The Dashboard — Interactive Election Night",
          subtitle="http://localhost:5173 — Vite proxies /api to Spring Boot.")

def feature_card(x, y, w, h, title, body, color):
    add_rect(s, x, y, w, h, CARD_BG, rounded=True, corner_radius=0.06)
    add_rect(s, x, y, 0.15, h, color)
    add_text(s, x + 0.3, y + 0.18, w - 0.5, 0.45,
             [(title, {"size": 14, "bold": True, "color": color})])
    add_text(s, x + 0.3, y + 0.65, w - 0.5, h - 0.85,
             [(body, {"size": 12, "color": TEXT})])

feature_card(0.6, 1.45, 6.0, 1.55,
             "Throughput card",
             "Big live ballots/sec number. Green/orange/red colour-coded — "
             "switch to synchronized in the dropdown and watch it drop.",
             GREEN)

feature_card(6.78, 1.45, 6.0, 1.55,
             "Controls panel",
             "Dropdowns for sync mode, schedule chunk, worker count, plus a "
             "rate slider. Apply restarts the pipeline in place.",
             NAVY)

feature_card(0.6, 3.1, 6.0, 1.55,
             "Candidate chart + winner banner",
             "Live bar chart of candidate votes. Banner turns green when "
             "someone breaks 50 %.",
             GREEN)

feature_card(6.78, 3.1, 6.0, 1.55,
             "Hour-of-day turnout",
             "24-bar curve showing the daily turnout shape (morning + evening "
             "peaks emerge as ballots stream in).",
             NAVY)

feature_card(0.6, 4.75, 12.18, 1.55,
             "Regions table",
             "Live per-region ballot count, sorted by total. Watch the early "
             "metro regions pull ahead, then rural regions catch up as the "
             "evening peak arrives.",
             NAVY)

add_rect(s, 0.6, 6.55, 12.2, 0.55, NAVY, rounded=True, corner_radius=0.2)
add_text(s, 0.8, 6.62, 11.8, 0.45,
         [("Switch sync mode from the dropdown and watch the throughput card collapse or recover in real time — the headline demo.",
           {"size": 13, "italic": True, "color": WHITE})],
         align=PP_ALIGN.CENTER)
page_number(s, 10, TOTAL)


# ---------------------------------------------------------------------
# Slide 11 — Lessons
# ---------------------------------------------------------------------

s = new_slide()
title_bar(s, "The Big Lessons")

def lesson_card(x, y, num, title, body, accent):
    add_rect(s, x, y, 6.0, 2.55, CARD_BG, rounded=True, corner_radius=0.06)
    add_rect(s, x, y, 0.18, 2.55, accent)
    add_text(s, x + 0.35, y + 0.15, 0.85, 0.85,
             [(num, {"size": 38, "bold": True, "color": accent})])
    add_text(s, x + 1.25, y + 0.2, 4.5, 0.6,
             [(title, {"size": 17, "bold": True, "color": NAVY})])
    add_text(s, x + 1.25, y + 0.85, 4.5, 1.7,
             [(body, {"size": 13, "color": TEXT})])

lesson_card(0.6, 1.45, "1", "Don't share state — give each thread its own.",
            "ThreadLocal + merge beats every shared-state strategy. Two to "
            "three times faster, with no synchronization in the hot loop.",
            GREEN)
lesson_card(6.78, 1.45, "2", "Among shared modes, mechanism barely matters.",
            "synchronized, ReentrantLock and atomic land within a small band. "
            "What kills you is the serialization itself, not the keyword.",
            ORANGE)
lesson_card(0.6, 4.1, "3", "Chunk size is a real knob.",
            "Worker bulk-pop granularity changes throughput by ~30 %. Smaller "
            "chunks = better work-stealing; larger = less lock churn.",
            RED)
lesson_card(6.78, 4.1, "4", "OpenMP concepts → Java primitives, 1:1.",
            "BlockingQueue, AtomicLong, synchronized, ReentrantLock — every "
            "textbook §5.8 idea has a first-class Java equivalent.",
            NAVY)

add_rect(s, 0.6, 6.85, 12.2, 0.45, NAVY, rounded=True, corner_radius=0.2)
add_text(s, 0.8, 6.9, 11.8, 0.4,
         [("If 2× of your runtime is one shared counter, you can't fix it with a faster lock — you have to stop sharing.",
           {"size": 14, "italic": True, "color": WHITE})],
         align=PP_ALIGN.CENTER)
page_number(s, 11, TOTAL)


# ---------------------------------------------------------------------
# Slide 12 — How to Run
# ---------------------------------------------------------------------

s = new_slide()
title_bar(s, "How to Run It — Dev Mode, Two Terminals")

add_rect(s, 0.6, 1.55, 12.2, 0.7, "#eef7ee", rounded=True, corner_radius=0.1)
add_text(s, 0.85, 1.7, 11.8, 0.4,
         [("Terminal 1 — Spring Boot backend on :8080",
           {"size": 14, "bold": True, "color": GREEN})])

add_rect(s, 0.6, 2.35, 12.2, 1.45, "#1e1e1e", rounded=True, corner_radius=0.04)
cmds_back = [
    "$ cd \"Vote Tally Java\"",
    "$ mvn spring-boot:run \\",
    "    -Dspring-boot.run.arguments=\\",
    "    \"--votetally.ballot-file=data/big.csv --votetally.default-rate=50000\"",
]
runs = []
for line in cmds_back:
    runs.append((line, {"size": 14, "color": "#e6e6e6", "font": "Menlo"}))
    runs.append("\n")
add_text(s, 0.85, 2.5, 11.8, 1.2, runs)

add_rect(s, 0.6, 3.95, 12.2, 0.7, "#eef2f9", rounded=True, corner_radius=0.1)
add_text(s, 0.85, 4.1, 11.8, 0.4,
         [("Terminal 2 — Vite dev server on :5173",
           {"size": 14, "bold": True, "color": NAVY})])

add_rect(s, 0.6, 4.75, 12.2, 1.4, "#1e1e1e", rounded=True, corner_radius=0.04)
cmds_front = [
    "$ cd \"Vote Tally Java/frontend\"",
    "$ npm install        # first time only",
    "$ npm run dev",
]
runs = []
for line in cmds_front:
    runs.append((line, {"size": 14, "color": "#e6e6e6", "font": "Menlo"}))
    runs.append("\n")
add_text(s, 0.85, 4.9, 11.8, 1.2, runs)

add_rect(s, 0.6, 6.3, 12.2, 0.6, "#fff7ed", rounded=True, corner_radius=0.1)
add_text(s, 0.85, 6.4, 11.8, 0.45,
         [("Open ", {"size": 15, "color": TEXT}),
          ("http://localhost:5173", {"size": 15, "bold": True, "color": ORANGE, "font": "Menlo"}),
          (" — the dashboard is live.", {"size": 15, "color": TEXT})])
page_number(s, 12, TOTAL)


# ---------------------------------------------------------------------
# Slide 13 — Thank You
# ---------------------------------------------------------------------

s = new_slide()
add_rect(s, 0, 0, 13.333, 7.5, DEEP_NAVY)
add_rect(s, 0, 5.0, 13.333, 0.1, RED)

add_text(s, 0.9, 1.9, 11.5, 1.8,
         [("Thank you.", {"size": 80, "bold": True, "color": WHITE})])
add_text(s, 0.9, 3.4, 11.5, 0.8,
         [("Questions?", {"size": 36, "italic": True, "color": ACCENT})])

add_text(s, 0.9, 5.3, 11.5, 0.5,
         [("Source", {"size": 14, "bold": True, "color": "#cfe1ff"}),
          (" — ", {"size": 14, "color": "#b6c8e3"}),
          ("Vote Tally Java/src/  +  frontend/src/",
           {"size": 14, "color": WHITE, "font": "Menlo"})])
add_text(s, 0.9, 5.75, 11.5, 0.5,
         [("Run", {"size": 14, "bold": True, "color": "#cfe1ff"}),
          (" — ", {"size": 14, "color": "#b6c8e3"}),
          ("mvn spring-boot:run  +  npm run dev",
           {"size": 14, "color": WHITE, "font": "Menlo"})])
add_text(s, 0.9, 6.2, 11.5, 0.5,
         [("Live demo", {"size": 14, "bold": True, "color": "#cfe1ff"}),
          (" — ", {"size": 14, "color": "#b6c8e3"}),
          ("http://localhost:5173",
           {"size": 14, "color": WHITE, "font": "Menlo"})])


out = HERE / "PRESENTATION.pptx"
prs.save(str(out))
print(f"  built {out.name}  ({out.stat().st_size // 1024} KB, "
      f"{len(prs.slides)} slides)")
