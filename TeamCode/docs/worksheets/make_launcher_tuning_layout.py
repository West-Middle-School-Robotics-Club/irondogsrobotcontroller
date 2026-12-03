"""
Makes the printable LAUNCHER TUNING controller layout (issue #5): which button does what in Launcher Tuning.
  Page 1  Gamepad 1                 (the hub holds a TARGET speed; change the target and P, I, D, F live)
  Page 2  Gamepad 2, optional       (a second person can change the same settings)

Run:   python3 make_launcher_tuning_layout.py
Needs: pip install reportlab
Makes: launcher-tuning-layout.pdf (in this folder)

Keep it in sync with opmodes/test/LauncherTuning.java. The start values are read from the code
(code_values.py), so they are never out of date. The gamepad drawing comes from make_controller_layout.py.
"""
import os
from datetime import date

from reportlab.lib import colors
from reportlab.lib.pagesizes import landscape, letter
from reportlab.lib.units import inch
from reportlab.pdfgen import canvas

from code_values import now
from make_controller_layout import (EDGE, GAMEPAD_LIFT, GREY, LABEL_TOPS, LEFT, NAVY, RIGHT, box, callout,
                                    draw_gamepad)

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "launcher-tuning-layout.pdf")

START_TARGET = "%g" % float(now("TARGET_RPM"))               # Launcher.java
SLOW_STEP = "%g" % float(now("SLOW_STEP_RPM"))               # "500" (Launcher.java)

GAMEPAD1 = {
    "A": ("FLYWHEEL on / off", "holds the TARGET speed on screen"),
    "B": ("STOP the flywheel", ""),
    "X": ("INTAKE + WATER WHEEL on / off", "feeds balls to the launcher"),
    "LB": ("SHOOT (hold)", "opens the gate ONLY (X feeds the balls). Times the shot"),
    "RT": ("SLOW STEP (hold)", SLOW_STEP + " RPM, let go = back to the target"),
    "DL": ("PICK the setting: back", "TARGET <- P <- I <- D <- F"),
    "DR": ("PICK the setting: next", "TARGET -> P -> I -> D -> F. Starts on TARGET"),
    "DU": ("RAISE the picked setting", "by the step size on screen"),
    "DD": ("LOWER the picked setting", "never goes below 0"),
    "Y": ("NEXT STEP SIZE", "TARGET 10 > 50 > 100 RPM. Gains 0.1 > 1 > 10"),
}

GAMEPAD2 = {
    "DL": ("PICK the setting: back", "same as gamepad 1"),
    "DR": ("PICK the setting: next", "same as gamepad 1"),
    "DU": ("RAISE the picked setting", "by the step size on screen"),
    "DD": ("LOWER the picked setting", "never goes below 0"),
    "RB": ("BIGGER STEP", "up to 100 RPM / 10"),
    "LB": ("SMALLER STEP", "down to 10 RPM / 0.1"),
}


def header(c, title, subtitle):
    c.setFillColor(NAVY)
    c.setFont("Helvetica-Bold", 22)
    c.drawString(0.45 * inch, 7.95 * inch, title)
    c.setFont("Helvetica", 10.5)
    c.setFillColor(colors.black)
    c.drawString(0.45 * inch, 7.68 * inch, subtitle)
    c.setFont("Helvetica", 7.5)
    c.setFillColor(GREY)
    c.drawString(0.45 * inch, 0.32 * inch, "WMS Irondogs  |  Launcher Tuning controller layout (#5)  |  code: "
                 "TeamCode/opmodes/test/LauncherTuning.java  |  worksheet: launcher-tuning.pdf  |  printed "
                 + date.today().isoformat())


def layout_page(c, jobs, title, subtitle):
    """Our header, the gamepad, and a callout for each button in jobs (unused buttons are not shown)."""
    header(c, title, subtitle)
    draw_gamepad(c)
    for side, rows in (("L", LEFT), ("R", RIGHT)):
        for (key, name, ax, ay), top in zip(rows, LABEL_TOPS):
            if key in jobs:
                dx, dy = EDGE.get(key, (0.0, 0.0))
                callout(c, side, top, name, (ax + dx, ay + dy + GAMEPAD_LIFT), jobs[key])


def main():
    c = canvas.Canvas(OUT, pagesize=landscape(letter))
    c.setTitle("Launcher Tuning Controller Layout")
    c.setAuthor("WMS Irondogs")

    # ---------- Page 1: gamepad 1 ----------
    layout_page(c, GAMEPAD1, "Launcher Tuning: Gamepad 1",
                "The hub holds a TARGET speed. One person can tune it all on gamepad 1.")
    box(c, 0.45, 0.55, 10.1, 1.25, "How to tune  (write the numbers down: the test forgets them when it stops!)", [
        [("Starts with the code's numbers: ", True), ("TARGET " + START_TARGET + " RPM and the P, I, D, F in "
                                                      "Launcher.java. \"Changing: TARGET, step 50 RPM\" = what moves.", False)],
        [("1. Steady: ", True), ("A, wait 3 s. \"Speed error\" small? Always a bit low = raise F a little.", False)],
        [("2. Then P: ", True), ("X to feed, hold LB for a few balls. Raise P (step 10, then 1) until \"Last shot\" "
                                 "comes back fast with no shaking.", False)],
        [("3. Target: ", True), ("pick TARGET and change it for the hit-rate test: short = raise, long = lower.", False)],
    ], size=9.5)
    c.showPage()

    # ---------- Page 2: gamepad 2, optional ----------
    layout_page(c, GAMEPAD2, "Launcher Tuning: Gamepad 2 (optional)",
                "Only if a second person helps: changes the SAME settings as gamepad 1. Pick it with START + B.")
    box(c, 0.45, 0.55, 10.1, 1.25, "Good to know", [
        "Gamepad 2 only changes the settings (TARGET, P, I, D, F). Spinning and shooting stay on gamepad 1.",
        "Gamepad 1's Y and gamepad 2's bumpers change the same step size.",
        "Every time the test starts, it goes back to the numbers in Launcher.java.",
    ], size=9.5)
    c.showPage()
    c.save()
    print("Wrote", OUT)


if __name__ == "__main__":
    main()
