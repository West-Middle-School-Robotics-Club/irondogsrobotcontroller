package org.firstinspires.ftc.teamcode.opmodes.test;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.subsystems.Launcher;

/**
 * TEST: find the launcher trigger gate's REST position, and how many degrees (and which way) it must turn to FIRE
 * (issue #5).
 *
 * The trigger servo (launcherTriggerServo) must be in SERVO mode, not continuous mode (11/30: it was in continuous
 * mode, so it kept turning into its stops, stalled and got hot). In servo mode a position (0 to 1) is an ANGLE.
 * This test moves the servo to positions you pick live, so nothing has to be changed in the code until you're done.
 * It starts from the numbers in Launcher.java.
 *
 * Gamepad 1:
 *   A                  go to REST
 *   B                  go to FIRE (REST + the FIRE angle)
 *   HOLD left bumper   FIRE while held, REST when let go (like shooting)
 *   Dpad UP / DOWN     move REST up / down by the step (the gate follows if it's at REST)
 *   RIGHT STICK        push RIGHT / LEFT: turn the gate away from REST, either way, smoothly (further = faster).
 *                      The gate goes to FIRE and follows; the screen shows how many degrees from REST
 *   Dpad RIGHT / LEFT  FIRE angle + / - one step (fine tuning)
 *   Right bumper       step size: fine (0.01 for REST, 1 degree for FIRE) <-> big (0.05, 5 degrees)
 *
 * How to use it:
 *   1. Flywheel OFF (this test doesn't run it), no balls, hands clear of the gate.
 *   2. REST: A, then dpad UP / DOWN until the gate fully BLOCKS the ball path. LISTEN: the servo must be quiet.
 *      Humming or buzzing = it is pushing against something and will get hot. Move REST a little until it's quiet.
 *   3. FIRE: push the right stick RIGHT or LEFT (whichever way opens the path) until the gate is just clear of the balls,
 *      then a few degrees more for room. Fine-tune with dpad RIGHT / LEFT. Quiet at FIRE too?
 *   4. Check: hold LB and let go a few times: REST blocks, FIRE clears.
 *   5. Copy the "Put in Launcher.java" lines into Launcher.java, build and deploy.
 *
 * Nothing moves during INIT (game rule G304.H), and nothing moves after START until you press a button or the stick.
 * Uses the servo directly (test-only, code-structure rule 8), so it can try positions the Launcher subsystem doesn't have.
 */
// Shown on the Driver Station while the trigger is being set up. Hide it afterwards: add @Disabled above @TeleOp (052).
@TeleOp(name = "Trigger Servo Test", group = "Tests")
public class TriggerServoTest extends LinearOpMode {

    // ---- Test settings (not robot tunables) ----
    // The servo this test moves: a spare servo on Control Hub servo port 4 (config type: Servo), NOT the real
    // launcherTriggerServo. To test the real gate again, change this to Launcher.TRIGGER_SERVO_NAME.
    static final String TEST_SERVO_NAME = "triggerTestServo";
    static final double REST_STEP_FINE = 0.01;      // position. 0.01 = about 2.7 degrees on a 270 degree range
    static final double REST_STEP_BIG = 0.05;
    static final double FIRE_STEP_FINE_DEGREES = 1.0;
    static final double FIRE_STEP_BIG_DEGREES = 5.0;
    static final double STICK_DEGREES_PER_S = 30.0; // right stick all the way = turns this many degrees per second
    // Stick readings smaller than this are ignored. 0.1 was too small: a drifting stick (resting at 0.1-0.2) kept
    // sending the gate to FIRE (11/30). The screen shows the stick reading.
    static final double STICK_DEADZONE = 0.25;

    @Override
    public void runOpMode() {
        Servo trigger = hardwareMap.tryGet(Servo.class, TEST_SERVO_NAME);
        double range = Launcher.TRIGGER_SERVO_RANGE_DEGREES;

        double rest = Launcher.TRIGGER_REST_POSITION;
        // The FIRE angle from REST, in degrees: + = toward position 1, - = toward position 0. Starts from the code.
        double fireDegrees = (Launcher.TRIGGER_FIRE_POSITION >= Launcher.TRIGGER_REST_POSITION ? 1 : -1)
                * Launcher.TRIGGER_TRAVEL_DEGREES;
        boolean fineSteps = true;
        String at = "not moved yet";
        ElapsedTime loopTimer = new ElapsedTime();

        // INIT: nothing moves (G304.H)
        while (opModeInInit()) {
            telemetry.addLine("=== TRIGGER SERVO TEST ===");
            telemetry.addData("Servo", trigger != null ? "CONNECTED ('" + TEST_SERVO_NAME + "')"
                    : "⚠️ NOT FOUND: '" + TEST_SERVO_NAME + "' missing in the DS config (type: Servo)");
            telemetry.addLine("The servo must be in SERVO mode (not continuous). Flywheel off, hands clear of the gate.");
            telemetry.addLine("Press START. Nothing moves until you press A, B, LB or push the right stick.");
            telemetry.update();
        }

        boolean lbWasDown = false;
        boolean stickWasPushed = false;
        loopTimer.reset();
        while (opModeIsActive()) {
            double dt = Math.min(0.1, loopTimer.seconds());  // seconds since the last loop (capped, in case of a hiccup)
            loopTimer.reset();
            double restStep = fineSteps ? REST_STEP_FINE : REST_STEP_BIG;
            double fireStep = fineSteps ? FIRE_STEP_FINE_DEGREES : FIRE_STEP_BIG_DEGREES;

            // ---- Change the numbers ----
            if (gamepad1.rightBumperWasPressed()) {
                fineSteps = !fineSteps;
            }
            if (gamepad1.dpadUpWasPressed()) {
                rest = clamp(round(rest + restStep));
            } else if (gamepad1.dpadDownWasPressed()) {
                rest = clamp(round(rest - restStep));
            }
            if (gamepad1.dpadRightWasPressed()) {
                fireDegrees += fireStep;
                at = "FIRE";
            } else if (gamepad1.dpadLeftWasPressed()) {
                fireDegrees -= fireStep;
                at = "FIRE";
            }
            double stick = gamepad1.right_stick_x;   // right = +, left = -
            boolean stickPushed = Math.abs(stick) > STICK_DEADZONE;
            if (stickPushed) {
                fireDegrees += stick * STICK_DEGREES_PER_S * dt;
                if (!stickWasPushed) {
                    at = "FIRE";   // only at the MOMENT the stick is pushed, so A / B still work while it's held or drifts
                }
            }
            stickWasPushed = stickPushed;
            // Keep FIRE inside the servo's range (position 0 to 1)
            fireDegrees = Math.max(-rest * range, Math.min((1.0 - rest) * range, fireDegrees));
            double fire = rest + fireDegrees / range;

            // ---- Move the servo ----
            boolean lbDown = gamepad1.left_bumper;
            if (gamepad1.aWasPressed() || (lbWasDown && !lbDown)) {
                at = "REST";
            }
            if (gamepad1.bWasPressed() || lbDown) {
                at = "FIRE";
            }
            lbWasDown = lbDown;
            if (trigger != null && at.equals("REST")) {
                trigger.setPosition(rest);    // follows dpad UP / DOWN live
            } else if (trigger != null && at.equals("FIRE")) {
                trigger.setPosition(fire);    // follows the stick and dpad RIGHT / LEFT live
            }

            // ---- Screen ----
            telemetry.addLine("=== TRIGGER SERVO TEST ===");
            telemetry.addLine("A rest | B / hold LB fire | dpad U/D rest | right stick L/R or dpad R/L fire angle | RB step");
            telemetry.addLine();
            telemetry.addData("Gate now at", at);
            telemetry.addData("Right stick", "%.2f  (ignored below %.2f)", stick, STICK_DEADZONE);
            telemetry.addData("REST", "%.2f   (step %.2f)", rest, restStep);
            telemetry.addData("FIRE", "%+.1f deg from REST  (position %.3f, step %.0f deg)", fireDegrees, fire, fireStep);
            if (fire <= 0.0 || fire >= 1.0) {
                telemetry.addLine("⚠️ FIRE is at the end of the servo's range: move REST the other way");
            }
            telemetry.addLine("Servo humming / buzzing at REST or FIRE = pushing on a stop: move it until quiet.");
            telemetry.addLine();
            telemetry.addLine("--- Put in Launcher.java ---");
            telemetry.addLine(String.format("TRIGGER_REST_POSITION = %.2f;", rest));
            telemetry.addLine(String.format("TRIGGER_TRAVEL_DEGREES = %.1f;", Math.abs(fireDegrees)));
            boolean codeIsPlus = Launcher.TRIGGER_FIRE_POSITION >= Launcher.TRIGGER_REST_POSITION;
            if ((fireDegrees >= 0) != codeIsPlus) {
                telemetry.addLine("TRIGGER_FIRE_POSITION: change the " + (codeIsPlus ? "+ to a -" : "- to a +"));
            } else {
                telemetry.addLine("TRIGGER_FIRE_POSITION: keep the " + (codeIsPlus ? "+" : "-"));
            }
            telemetry.update();
        }
        // Stopping leaves the servo where it is (a servo holds its last position until the robot is turned off)
    }

    private static double clamp(double position) {
        return Math.max(0.0, Math.min(1.0, position));
    }

    /** Round to 2 decimals, so 0.01 steps land exactly on 0.20, 0.21... */
    private static double round(double position) {
        return Math.round(position * 100.0) / 100.0;
    }
}
