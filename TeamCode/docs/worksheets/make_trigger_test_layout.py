"""
Makes the printable TRIGGER SERVO TEST controller layout (issue #5): which button does what in Trigger Servo Test,
plus the steps to find the gate's REST position and FIRE angle.

Run:   python3 make_trigger_test_layout.py
Needs: pip install reportlab
Makes: trigger-test-layout.pdf (in this folder)

Keep it in sync with opmodes/test/TriggerServoTest.java. The step sizes and start values are read from the code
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

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "trigger-test-layout.pdf")

REST_FINE, REST_BIG = now("REST_STEP_FINE"), now("REST_STEP_BIG")
FIRE_FINE = "%g" % float(now("FIRE_STEP_FINE_DEGREES"))
FIRE_BIG = "%g" % float(now("FIRE_STEP_BIG_DEGREES"))
STICK_SPEED = "%g" % float(now("STICK_DEGREES_PER_S"))

JOBS = {
    "A": ("Go to REST", "the gate should BLOCK the balls"),
    "B": ("Go to FIRE", "REST + the FIRE angle"),
    "LB": ("FIRE while held", "let go = REST (like shooting)"),
    "DU": ("REST up", "by the step; the gate follows if at REST"),
    "DD": ("REST down", "by the step"),
    "RS": ("FIRE ANGLE: push RIGHT / LEFT", "either way from REST, smooth (up to " + STICK_SPEED + " deg/s)"),
    "DR": ("FIRE angle + " + FIRE_FINE + " deg", "fine tuning (" + FIRE_BIG + " deg with big steps)"),
    "DL": ("FIRE angle - " + FIRE_FINE + " deg", "fine tuning (" + FIRE_BIG + " deg with big steps)"),
    "RB": ("STEP SIZE: fine / big", "REST " + REST_FINE + " / " + REST_BIG + ",  FIRE " + FIRE_FINE + " / " + FIRE_BIG + " deg"),
}


def main():
    c = canvas.Canvas(OUT, pagesize=landscape(letter))
    c.setTitle("Trigger Servo Test Controller Layout")
    c.setAuthor("WMS Irondogs")

    c.setFillColor(NAVY)
    c.setFont("Helvetica-Bold", 22)
    c.drawString(0.45 * inch, 7.95 * inch, "Trigger Servo Test: Gamepad 1")
    c.setFont("Helvetica", 10.5)
    c.setFillColor(colors.black)
    c.drawString(0.45 * inch, 7.68 * inch, "Find the launcher gate's REST position and FIRE angle live. Servo in SERVO "
                 "mode (not continuous). Flywheel OFF, hands clear.")

    draw_gamepad(c)
    for side, rows in (("L", LEFT), ("R", RIGHT)):
        for (key, name, ax, ay), top in zip(rows, LABEL_TOPS):
            if key in JOBS:
                dx, dy = EDGE.get(key, (0.0, 0.0))
                callout(c, side, top, name, (ax + dx, ay + dy + GAMEPAD_LIFT), JOBS[key])

    box(c, 0.45, 0.55, 10.1, 1.25, "How to use it  (nothing moves until you press a button or push the stick)", [
        [("1. REST: ", True), ("A, then dpad UP / DOWN until the gate BLOCKS the balls. Listen: humming / buzzing = pushing "
                               "on a stop (gets hot). Move it until quiet.", False)],
        [("2. FIRE: ", True), ("push the right stick RIGHT or LEFT (the way that opens the path) until the gate just clears "
                               "the balls, then a few degrees more. Dpad R / L to fine-tune.", False)],
        [("3. Check: ", True), ("hold LB and let go a few times: REST blocks, FIRE clears, servo quiet at both.", False)],
        [("4. Save: ", True), ("copy the \"Put in Launcher.java\" lines from the screen into Launcher.java "
                               "(REST, TRAVEL_DEGREES, keep + or change to -).", False)],
    ], size=9.5)

    c.setFont("Helvetica", 7.5)
    c.setFillColor(GREY)
    c.drawString(0.45 * inch, 0.32 * inch, "WMS Irondogs  |  Trigger Servo Test controller layout (#5)  |  code: "
                 "TeamCode/opmodes/test/TriggerServoTest.java, subsystems/Launcher.java  |  printed "
                 + date.today().isoformat())
    c.showPage()
    c.save()
    print("Wrote", OUT)


if __name__ == "__main__":
    main()
