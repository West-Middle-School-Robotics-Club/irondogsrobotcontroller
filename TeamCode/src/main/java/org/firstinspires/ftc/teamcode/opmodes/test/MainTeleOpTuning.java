package org.firstinspires.ftc.teamcode.opmodes.test;

import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.Alliance;
import org.firstinspires.ftc.teamcode.Robot;
import org.firstinspires.ftc.teamcode.opmodes.teleop.MainTeleOp;
import org.firstinspires.ftc.teamcode.opmodes.teleop.OperatorControls;
import org.firstinspires.ftc.teamcode.subsystems.Launcher;

import java.util.Arrays;

/**
 * MAIN TELEOP TUNING (decision 082): the REAL Main TeleOp, plus live flywheel tuning (TARGET, P, I, D, F).
 *
 * Why: the flywheel can act differently in Launcher Tuning and in a match. In Main TeleOp the robot is driving, so the
 * drive motors pull on the battery while the flywheel runs. Here you tune in that same situation: everything is exactly
 * Main TeleOp (driving, operator buttons, lights, match screen), because this class IS Main TeleOp with one extra step
 * each loop (MainTeleOp.duringMatchLoop()).
 *
 * Driver (gamepad 1): the same as Main TeleOp.
 * Operator (gamepad 2): the same as Main TeleOp (Y shoot, A water wheel, left trigger eject, right trigger SLOW STEP), PLUS
 * the buttons Main TeleOp doesn't use:
 *   Dpad LEFT / RIGHT     pick the setting: TARGET, P, I, D or F
 *   Dpad UP / DOWN        raise / lower it by the step (applied right away)
 *   RIGHT / LEFT BUMPER   bigger / smaller step.  TARGET: 10 / 50 / 100 RPM.  Gains: 0.1 / 1 / 10
 * "Last shot" (Y pressed) shows how far the speed dropped and how fast it came back, like in Launcher Tuning.
 *
 * It starts with the numbers in Launcher.java (TARGET_RPM and the VELOCITY_ gains), so nothing changes until a dpad
 * press. Nothing is SAVED: write the numbers down and put them in Launcher.java (TARGET_RPM, READY_RPM about 95% of it,
 * VELOCITY_P / I / D / F). Then Main TeleOp RED / BLUE use them.
 *
 * The lights show RED (the alliance doesn't matter for tuning).
 */
@TeleOp(name = "Main TeleOp Tuning", group = "Tests")
public class MainTeleOpTuning extends MainTeleOp {

    // ---- Tuning settings (not robot tunables), the same as Launcher Tuning ----
    static final double[] TARGET_STEPS_RPM = {10.0, 50.0, 100.0};  // TARGET step sizes to pick from (RPM)
    static final double[] GAIN_STEPS = {0.1, 1.0, 10.0};           // gain step sizes to pick from
    static final int START_STEP_INDEX = 1;              // start on the middle step: 50 RPM for TARGET, 1.0 for the gains
    static final double MAX_TARGET_RPM = 6000.0;        // the 5203 1:1 motor's top speed is about 6000 RPM
    static final double RECOVERED_FRACTION = 0.97;      // "back to speed" = at least 97% of the speed before the shot
    static final double SHOT_WATCH_MAX_S = 5.0;         // stop measuring a shot after this long

    // The settings, in the order dpad LEFT / RIGHT goes through them. 0 = TARGET, then the gains P, I, D, F.
    private static final String[] SETTING_NAMES = {"TARGET", "P", "I", "D", "F"};
    private static final int TARGET = 0;

    private DcMotorEx directMotor;                  // test-only direct access, ONLY to change the gains (rule 8)
    private boolean started = false;                // the first loop reads the gains from the hub
    private final double[] gains = new double[4];   // P, I, D, F
    private final double[] sentGains = new double[4];  // the gains last sent to the hub
    private double targetRpm = Launcher.TARGET_RPM;
    private int picked = TARGET;
    private int stepIndex = START_STEP_INDEX;

    // Shot measuring: from the moment Y is pressed, the lowest speed and how long until it's back up
    private boolean watchingShot = false;
    private double speedBeforeShot = 0.0;
    private double lowestSpeed = 0.0;
    private double lowestAtSeconds = 0.0;
    private final ElapsedTime shotTimer = new ElapsedTime();
    private String shotSetting = "";
    private String lastShot = "none yet (A water wheel, then hold Y)";

    @Override
    protected Alliance alliance() {
        return Alliance.RED;
    }

    @Override
    protected void duringMatchLoop(Robot robot) {
        if (!started) {
            started = true;
            try {
                directMotor = hardwareMap.get(DcMotorEx.class, Launcher.FLYWHEEL_NAME);
                // Start from what the hub uses now: the Launcher gave it the VELOCITY_ gains from Launcher.java
                PIDFCoefficients hub = directMotor.getPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER);
                gains[0] = hub.p;
                gains[1] = hub.i;
                gains[2] = hub.d;
                gains[3] = hub.f;
                System.arraycopy(gains, 0, sentGains, 0, gains.length);
            } catch (Exception e) {
                directMotor = null;
            }
        }

        // ---------- Gamepad 2 dpad + bumpers: the settings (read each "was pressed" only once per loop) ----------
        if (gamepad2.dpadRightWasPressed()) {
            picked = (picked + 1) % SETTING_NAMES.length;
        } else if (gamepad2.dpadLeftWasPressed()) {
            picked = (picked + SETTING_NAMES.length - 1) % SETTING_NAMES.length;
        }
        if (gamepad2.dpadUpWasPressed()) {
            changePicked(+1);
        } else if (gamepad2.dpadDownWasPressed()) {
            changePicked(-1);
        }
        if (gamepad2.rightBumperWasPressed()) {
            stepIndex = Math.min(GAIN_STEPS.length - 1, stepIndex + 1);
        } else if (gamepad2.leftBumperWasPressed()) {
            stepIndex = Math.max(0, stepIndex - 1);
        }

        // ---------- Send the gains (only when they changed: every hub message slows the loop) ----------
        if (directMotor != null && !Arrays.equals(gains, sentGains)) {
            directMotor.setVelocityPIDFCoefficients(gains[0], gains[1], gains[2], gains[3]);
            System.arraycopy(gains, 0, sentGains, 0, gains.length);
        }

        // ---------- Hold OUR target, except during the SLOW STEP (OperatorControls handles that) ----------
        // OperatorControls puts the flywheel back on Launcher.TARGET_RPM when the right trigger is let go; this changes
        // it to the tuned target in the same loop.
        boolean slowStep = OperatorControls.SLOW_STEP_ENABLED && gamepad2.right_trigger > OperatorControls.TRIGGER_HELD;
        if (!slowStep && robot.launcher.getTargetRpm() != targetRpm) {
            robot.launcher.spinAtRpm(targetRpm);
        }

        // ---------- Shot measuring (Y pressed) ----------
        double speed = Math.abs(robot.launcher.getRpm());
        if (gamepad2.yWasPressed()) {
            watchingShot = true;
            shotSetting = String.format("%.0f RPM, P %s F %s", targetRpm, trim(gains[0]), trim(gains[3]));
            speedBeforeShot = speed;
            lowestSpeed = speed;
            lowestAtSeconds = 0.0;
            shotTimer.reset();
        }
        if (watchingShot) {
            if (speed < lowestSpeed) {
                lowestSpeed = speed;
                lowestAtSeconds = shotTimer.seconds();
            }
            boolean dipped = lowestSpeed < RECOVERED_FRACTION * speedBeforeShot;
            boolean backUp = speed >= RECOVERED_FRACTION * speedBeforeShot;
            String result = null;
            if (dipped && backUp) {
                result = String.format("%.0f -> %.0f RPM (-%.0f%%), back in %.2f s", speedBeforeShot, lowestSpeed,
                        dropPercent(speedBeforeShot, lowestSpeed), shotTimer.seconds() - lowestAtSeconds);
            } else if (shotTimer.seconds() > SHOT_WATCH_MAX_S) {
                result = dipped
                        ? String.format("%.0f -> %.0f RPM (-%.0f%%), NOT back in %.0f s", speedBeforeShot, lowestSpeed,
                                dropPercent(speedBeforeShot, lowestSpeed), SHOT_WATCH_MAX_S)
                        : "no ball went through (the speed didn't drop)";
            }
            if (result != null) {
                lastShot = shotSetting + ":  " + result;
                watchingShot = false;
            }
        }

        // ---------- Telemetry (at the top of the Main TeleOp screen) ----------
        telemetry.addLine("=== MAIN TELEOP TUNING (nothing saved: write the numbers down) ===");
        telemetry.addLine("GP2: dpad L/R pick | dpad U/D change | RB/LB step size");
        telemetry.addData(">> Changing", "%s, step %s%s", SETTING_NAMES[picked], trim(stepFor(picked)),
                picked == TARGET ? " RPM" : "");
        telemetry.addData("Tuned", "TARGET %.0f RPM | P %s  I %s  D %s  F %s", targetRpm,
                trim(gains[0]), trim(gains[1]), trim(gains[2]), trim(gains[3]));
        telemetry.addData("Speed error", "%+.0f RPM  (- = too slow)", speed - (slowStep ? Launcher.SLOW_STEP_RPM : targetRpm));
        telemetry.addData("Last shot", lastShot);
        if (directMotor == null) {
            telemetry.addLine("⚠️ launcherMotor not found: the gains can't be changed");
        }
        telemetry.addLine();
    }

    /** The step a press changes this setting by: RPM for TARGET, a plain number for the gains. */
    private double stepFor(int setting) {
        return setting == TARGET ? TARGET_STEPS_RPM[stepIndex] : GAIN_STEPS[stepIndex];
    }

    /** Raise (+1) or lower (-1) the picked setting by its step. Nothing goes below 0. */
    private void changePicked(int direction) {
        double step = direction * stepFor(picked);
        if (picked == TARGET) {
            targetRpm = Math.max(0.0, Math.min(MAX_TARGET_RPM, targetRpm + step));
        } else {
            int gain = picked - 1;   // settings 1..4 are gains 0..3 (P, I, D, F)
            gains[gain] = Math.max(0.0, gains[gain] + step);
        }
    }

    private static double dropPercent(double before, double lowest) {
        return before > 0 ? 100.0 * (before - lowest) / before : 0.0;
    }

    /** A number without extra zeros: 10 -> "10", 0.5 -> "0.5", 0.001 -> "0.001". */
    private static String trim(double value) {
        String text = String.format("%.3f", value);
        return text.replaceAll("0+$", "").replaceAll("\\.$", "");
    }
}
