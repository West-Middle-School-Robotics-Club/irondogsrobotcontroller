package org.firstinspires.ftc.teamcode.opmodes.test;

import com.qualcomm.robotcore.eventloop.opmode.Disabled;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.util.ElapsedTime;

/**
 * TEST: the simplest check of the launcher trigger gate (issue #5). STANDALONE: everything it needs is in this file,
 * and it doesn't use or change any other code (not even Launcher.java's positions).
 *
 * The gate has ONE move:
 *   CLOSED = HOME = position 0.0: the gate is down, in the ball path, and the servo HOLDS it there.
 *   OPEN   = 45 degrees to the RIGHT of HOME, out of the ball path, so a ball can be launched.
 * and back to HOME. Nothing else.
 *
 * Gamepad 1:
 *   A   open / close (each press switches)
 *   X   AUTO: open and close by itself every AUTO_SWITCH_S seconds. X again = stop (the gate closes)
 *
 * Speed: in servo mode the servo always moves as fast as it can to the new position. Nothing to set.
 * Hold: a servo keeps holding its position while the robot is on. Push the closed gate gently with a finger:
 * it should push back and not move. Humming = it is pressing on something: re-seat the arm one tooth.
 *
 * Before the first run:
 *   1. The servo must be in SERVO mode (goBILDA servo programmer, switch on "S", press P), not continuous.
 *   2. Driver Station config: "launcherTriggerServo", type Servo.
 *   3. Take the gate arm OFF. Press START: the servo goes to HOME (0) and holds. Attach the arm pointing down,
 *      blocking the balls. Then A: it should turn RIGHT about 45 degrees.
 *
 * Nothing moves during INIT (game rule G304.H). The gate goes to CLOSED when you press START.
 * Flywheel OFF (this test doesn't run it), no balls, hands clear of the gate.
 * Uses the servo directly (test-only, code-structure rule 8).
 */
// Hidden on the Driver Station (decision 052). To use it: delete the @Disabled line below, then build and deploy.
@Disabled
@TeleOp(name = "Trigger Open Close Test", group = "Tests")
public class TriggerOpenCloseTest extends LinearOpMode {

    // ---- Everything this test needs ----
    static final String SERVO_NAME = "launcherTriggerServo";  // Driver Station config name (type: Servo)
    static final double HOME_POSITION = 0.0;    // CLOSED: gate down, blocks the balls
    static final double OPEN_DEGREES = 45.0;    // how far it turns RIGHT to open
    // How many degrees the servo turns from position 0 to 1. goBILDA 2000 series in servo mode: 300 degrees over
    // 500-2500 us; the SDK sends 600-2400 us, so 0 to 1 = 270 degrees.
    static final double SERVO_RANGE_DEGREES = 270.0;
    static final double OPEN_POSITION = HOME_POSITION + OPEN_DEGREES / SERVO_RANGE_DEGREES;  // 45 / 270 = 0.167
    static final double AUTO_SWITCH_S = 1.0;    // AUTO mode: seconds between open and close

    @Override
    public void runOpMode() {
        Servo trigger = hardwareMap.tryGet(Servo.class, SERVO_NAME);

        // INIT: nothing moves (G304.H)
        while (opModeInInit()) {
            telemetry.addLine("=== TRIGGER OPEN / CLOSE TEST ===");
            telemetry.addData("Servo", trigger != null ? "CONNECTED ('" + SERVO_NAME + "')"
                    : "⚠️ NOT FOUND: '" + SERVO_NAME + "' missing in the DS config (type: Servo)");
            telemetry.addLine("Servo in SERVO mode. Flywheel off, hands clear of the gate.");
            telemetry.addLine("START = gate CLOSED (home). Then A = open / close, X = auto.");
            telemetry.update();
        }

        boolean open = false;
        boolean auto = false;
        ElapsedTime autoTimer = new ElapsedTime();

        while (opModeIsActive()) {
            if (gamepad1.aWasPressed()) {
                auto = false;          // a manual press takes over from AUTO
                open = !open;
            }
            if (gamepad1.xWasPressed()) {
                auto = !auto;
                open = false;          // AUTO starts from, and stops at, CLOSED
                autoTimer.reset();
            }
            if (auto && autoTimer.seconds() >= AUTO_SWITCH_S) {
                open = !open;
                autoTimer.reset();
            }

            if (trigger != null) {
                trigger.setPosition(open ? OPEN_POSITION : HOME_POSITION);
            }

            telemetry.addLine("=== TRIGGER OPEN / CLOSE TEST ===");
            telemetry.addLine("A = open / close | X = auto on / off");
            telemetry.addLine();
            telemetry.addData("Gate", open ? "OPEN (45 deg right)" : "CLOSED (home, holding)");
            telemetry.addData("Auto", auto ? String.format("ON, switching every %.1f s", AUTO_SWITCH_S) : "off");
            telemetry.addData("Position sent", "%.3f  (home %.3f, open %.3f)",
                    open ? OPEN_POSITION : HOME_POSITION, HOME_POSITION, OPEN_POSITION);
            if (trigger == null) {
                telemetry.addLine("⚠️ Servo not found: nothing moves");
            }
            telemetry.update();
        }
        if (trigger != null) {
            trigger.setPosition(HOME_POSITION);   // leave it CLOSED
        }
    }
}
