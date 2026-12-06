package org.firstinspires.ftc.teamcode.opmodes.test;

import com.qualcomm.robotcore.eventloop.opmode.Disabled;
import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.eventloop.opmode.TeleOp;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.PIDFCoefficients;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.external.navigation.CurrentUnit;
import org.firstinspires.ftc.teamcode.subsystems.Intake;
import org.firstinspires.ftc.teamcode.subsystems.Launcher;
import org.firstinspires.ftc.teamcode.subsystems.Power;

import java.util.Arrays;

/**
 * LAUNCHER TUNING (was "Launcher Test"): tune the flywheel's steady speed (issue #5, decisions 032, 071).
 * The hub holds a TARGET SPEED (RPM) with its built-in PIDF controller, using the encoder, the same way Main TeleOp
 * runs the flywheel. The target and the gains are changed LIVE (gamepad 1 or 2), no redeploy.
 * (12/2: the old POWER mode, a fixed power, is gone: Main TeleOp only uses the speed control now.)
 *
 * PIDF in one line each (for a flywheel, F and P do almost all the work):
 *   F  feedforward: the power needed for the target speed, so the motor starts out close
 *   P  proportional: pushes harder the further the speed is below the target (brings it back after a shot)
 *   I  integral: fixes a small error that never goes away. Usually tiny or 0 for a flywheel
 *   D  derivative: damps wobble. Usually 0 for a flywheel
 *
 * The SETTINGS you can change: TARGET (RPM), P, I, D, F. They start at the values in Launcher.java
 * (TARGET_RPM; the gains the Launcher gives the hub), so nothing changes until someone presses a button.
 *
 * Gamepad 1 (everything can be done with gamepad 1 alone):
 *   A                   Spin on / off (toggle)
 *   B                   STOP
 *   X                   Intake + water wheel ON / OFF, the shooting way (intake IN, water wheel UP), to feed balls
 *   HOLD Left Bumper    SHOOT: trigger servo (gate) to FIRE. ONLY the gate: the intake + water wheel stay as X set them,
 *                       so press X first to feed balls up to the gate. Let go = gate back to REST.
 *                       Also measures the shot ("Last shot")
 *   HOLD R2 (right trigger)  SLOW STEP: the flywheel holds Launcher.SLOW_STEP_RPM (500) instead of the target.
 *                       Let go = back to the target. Watch the "Speed error graph" (hard braking, see Launcher)
 *   Dpad LEFT / RIGHT   pick the setting: TARGET, P, I, D or F
 *   Dpad UP / DOWN      raise / lower the picked setting by its step (applied right away)
 *   Y                   next step size. TARGET: 10 -> 50 -> 100 RPM.  Gains: 0.1 -> 1 -> 10
 * The flywheel direction is set in Launcher.MOTOR_REVERSED (checked: true).
 * Gamepad 2 (optional, so a second person can tune; changes the same settings as gamepad 1):
 *   Dpad LEFT / RIGHT   pick the setting
 *   Dpad UP / DOWN      raise / lower it
 *   RIGHT / LEFT BUMPER bigger / smaller step
 *
 * How to tune (also in the tuning guide, Launcher section):
 *   1. A to spin. "Speed error" should be small once the speed settles. Too slow all the time? Raise F a little
 *   2. X to feed balls, hold LB to shoot. Raise P until the speed comes back quickly after a shot
 *      ("Last shot: back in ...") without wobbling around the target. Too much P = the speed shakes
 *   3. Change TARGET for the hit-rate test: shots short? raise it. Too far? lower it
 *   4. Write the TARGET, P, I, D and F down and put them in Launcher.java (TARGET_RPM, READY_RPM = about 95% of it,
 *      VELOCITY_P / I / D / F)
 * Nothing is SAVED: every time this starts, it goes back to the values in Launcher.java. Write them down!
 *
 * Loop speed (11/29): the trigger gate is handled FIRST in each loop, the gains are only sent to the hub when they change,
 * and fast reads are on (Power.useFastReads()), so LB opens the gate as soon as possible. "Loop time" shows how long one
 * loop takes. "Speed error graph" = speed minus target over the last 3 seconds (newest bar on the right; middle = on
 * target, lower = too slow).
 *
 * Speed stuck at 0? Check the flywheel's encoder cable (11/25: the cables' pinout was wrong). STOP right away: with no
 * encoder, the hub thinks the flywheel is stopped and pushes it at FULL power.
 *
 * Hardware config name in Driver Station: "launcherMotor" (goBILDA 5203 Series, exact type, see decision 008)
 */
// Hidden on the Driver Station like the other tests (decision 052): "Main TeleOp Tuning" tunes the flywheel now (082).
// To use this one again, delete the @Disabled line below.
@Disabled
@TeleOp(name = "Launcher Tuning", group = "Tests")
public class LauncherTuning extends LinearOpMode {

    // ---- Tuning settings (not robot tunables) ----
    static final double[] TARGET_STEPS_RPM = {10.0, 50.0, 100.0};  // TARGET step sizes to pick from (RPM)
    static final double[] GAIN_STEPS = {0.1, 1.0, 10.0};           // gain step sizes to pick from
    static final int START_STEP_INDEX = 1;              // start on the middle step: 50 RPM for TARGET, 1.0 for the gains
    static final double MAX_TARGET_RPM = 6000.0;        // the 5203 1:1 motor's top speed is about 6000 RPM
    static final double RECOVERED_FRACTION = 0.97;      // "back to speed" = at least 97% of the speed before the shot
    static final double SHOT_WATCH_MAX_S = 5.0;         // stop measuring a shot after this long
    static final double TRIGGER_PRESSED = 0.5;          // R2 counts as "pressed" past halfway (it is analog)

    // The settings, in the order dpad LEFT / RIGHT goes through them. 0 = TARGET, then the gains P, I, D, F.
    private static final String[] SETTING_NAMES = {"TARGET", "P", "I", "D", "F"};
    private static final int TARGET = 0;

    private DcMotorEx directMotor;  // test-only direct motor access (code-structure rule 8)
    private final double[] gains = new double[4];  // P, I, D, F
    private double[] sentGains = null;             // the gains last sent to the hub (null = none sent yet)
    private double sentTicksPerSecond = Double.NaN; // the speed last sent to the hub (NaN = must send it)

    private double targetRpm = Launcher.TARGET_RPM;
    private int picked = TARGET;                   // start on TARGET
    private int stepIndex = START_STEP_INDEX;      // which entry of TARGET_STEPS_RPM / GAIN_STEPS a press changes by

    @Override
    public void runOpMode() {
        Launcher launcher = new Launcher(hardwareMap);   // gives the hub the gains from Launcher.java
        Intake intake = new Intake(hardwareMap);  // X feeds balls to the launcher
        Power hubs = new Power(hardwareMap);   // the REV hubs: used here only for fast reads
        // Fast reads: every loop below MUST start with hubs.clearReadCache(), or the encoder looks frozen
        hubs.useFastReads();
        ElapsedTime loopTimer = new ElapsedTime();

        try {
            directMotor = hardwareMap.get(DcMotorEx.class, Launcher.FLYWHEEL_NAME);
            directMotor.setDirection(Launcher.MOTOR_REVERSED ? DcMotorSimple.Direction.REVERSE : DcMotorSimple.Direction.FORWARD);
            // Start the gains from what the hub uses now (the Launcher just gave it ours)
            PIDFCoefficients hub = directMotor.getPIDFCoefficients(DcMotor.RunMode.RUN_USING_ENCODER);
            gains[0] = hub.p;
            gains[1] = hub.i;
            gains[2] = hub.d;
            gains[3] = hub.f;
        } catch (Exception e) {
            directMotor = null;
        }

        boolean isSpinning = false;
        boolean intakeOn = false;  // intake + water wheel, the shooting way

        // Shot measuring: from the moment the gate opens, the lowest speed and how long until it's back up
        boolean watchingShot = false;
        double speedBeforeShot = 0.0;
        double lowestSpeed = 0.0;
        ElapsedTime shotTimer = new ElapsedTime();
        double lowestAtSeconds = 0.0;
        String shotSetting = "";   // the target + gains at the moment of the shot
        String lastShot = "none yet (X to feed, then hold left bumper)";

        // INIT loop: nothing moves (G304.H)
        while (opModeInInit()) {
            hubs.clearReadCache();
            telemetry.addLine("=== LAUNCHER TUNING (target speed + PIDF) ===");
            if (launcher.isConnected()) {
                telemetry.addData("Hardware Status", "CONNECTED ('%s')", Launcher.FLYWHEEL_NAME);
                telemetry.addData("Target", "%.0f RPM", targetRpm);
                telemetry.addData("PIDF", gainText());
            } else {
                telemetry.addData("Hardware Status", "⚠️ NOT FOUND ('%s' missing in DS config)", Launcher.FLYWHEEL_NAME);
                telemetry.addLine("Check Driver Station configuration: name must be 'launcherMotor'");
            }
            telemetry.addLine();
            telemetry.addLine("Press START. Nobody in front of the launcher!");
            telemetry.update();
        }
        launcher.resetTrigger();   // START: trigger CLOSED (blocks the balls) until LB opens it
        loopTimer.reset();

        while (opModeIsActive()) {
            hubs.clearReadCache();   // fresh encoder readings for this loop (fast reads)
            double loopMs = loopTimer.milliseconds();
            loopTimer.reset();

            // ---------- Trigger servo FIRST, so LB opens the gate with as little delay as possible ----------
            // Held = FIRE, not held = REST, checked every loop (the servo only gets a new command when it changes).
            double speed = Math.abs(launcher.getRpm());  // RPM, size only, so a flipped direction still measures
            if (gamepad1.left_bumper) {
                launcher.fire();
            } else {
                launcher.resetTrigger();
            }
            boolean shotStarted = gamepad1.leftBumperWasPressed();  // starts the shot measuring below

            // ---------- Gamepad 1: settings ----------
            // Read each "was pressed" only ONCE per loop: reading it clears it
            if (gamepad1.dpadRightWasPressed()) {
                picked = (picked + 1) % SETTING_NAMES.length;
            } else if (gamepad1.dpadLeftWasPressed()) {
                picked = (picked + SETTING_NAMES.length - 1) % SETTING_NAMES.length;
            }
            if (gamepad1.dpadUpWasPressed()) {
                changePicked(+1);
            } else if (gamepad1.dpadDownWasPressed()) {
                changePicked(-1);
            }
            if (gamepad1.yWasPressed()) {
                stepIndex = (stepIndex + 1) % GAIN_STEPS.length;  // small -> big -> smallest -> ...
            }

            // ---------- Gamepad 1: spin, stop, intake ----------
            // X = intake + water wheel on / off, the same way Main TeleOp shoots: intake IN, water wheel UP.
            // LB (SHOOT) does NOT run them: it only opens the gate. X first, so the balls are already waiting at the gate.
            if (gamepad1.xWasPressed()) {
                intakeOn = !intakeOn;
            }
            if (intakeOn) {
                intake.in();
                intake.waterWheelUp();
            } else {
                intake.stop();
            }

            if (gamepad1.aWasPressed()) {
                isSpinning = !isSpinning;
            }
            if (gamepad1.bWasPressed()) {
                isSpinning = false;
            }

            // ---------- Gamepad 2: the same settings ----------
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
                stepIndex = Math.min(GAIN_STEPS.length - 1, stepIndex + 1);  // bigger step
            } else if (gamepad2.leftBumperWasPressed()) {
                stepIndex = Math.max(0, stepIndex - 1);                      // smaller step
            }

            // ---------- Run the flywheel ----------
            boolean slowStep = gamepad1.right_trigger > TRIGGER_PRESSED;  // R2 held = SLOW STEP
            double holding = slowStep ? Launcher.SLOW_STEP_RPM : targetRpm;
            if (directMotor != null && isSpinning) {
                holdSpeed(holding);   // sends new gains / a new target as soon as they change
            } else {
                coast();              // off = cut the power and let it coast down (no hard braking)
            }

            // ---------- Shot measuring (the trigger was already moved at the top of the loop) ----------
            if (shotStarted) {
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
                    result = String.format("%.0f -> %.0f RPM (-%.0f%%), back in %.2f s",
                            speedBeforeShot, lowestSpeed, dropPercent(speedBeforeShot, lowestSpeed),
                            shotTimer.seconds() - lowestAtSeconds);
                } else if (shotTimer.seconds() > SHOT_WATCH_MAX_S) {
                    result = dipped
                            ? String.format("%.0f -> %.0f RPM (-%.0f%%), NOT back in %.0f s", speedBeforeShot,
                                    lowestSpeed, dropPercent(speedBeforeShot, lowestSpeed), SHOT_WATCH_MAX_S)
                            : "no ball went through (the speed didn't drop)";
                }
                if (result != null) {
                    lastShot = shotSetting + ":  " + result;
                    watchingShot = false;
                }
            }

            // ---------- Telemetry ----------
            telemetry.addLine("=== LAUNCHER TUNING ===");
            telemetry.addLine("GP1: A spin | B stop | X intake | hold LB SHOOT (gate only: X feeds) | hold R2 SLOW STEP");
            telemetry.addLine("GP1: dpad L/R pick setting | dpad U/D change it | Y step size");
            telemetry.addLine("GP2 (optional): dpad = same | RB/LB bigger / smaller step");
            telemetry.addLine();
            telemetry.addData(">> Changing", "%s, step %s%s", SETTING_NAMES[picked], trim(stepFor(picked)),
                    picked == TARGET ? " RPM" : "");
            telemetry.addData("Target", "%.0f RPM%s", holding, slowStep ? "  (SLOW STEP, R2 held)" : "");
            telemetry.addData("PIDF", gainText());
            telemetry.addLine();
            telemetry.addData("Spinning", isSpinning ? "ON" : "OFF");
            telemetry.addData("Intake + water wheel", intakeOn ? "ON (feeding)" : "off   (X to start: LB only opens the gate)");
            telemetry.addData("Speed", "%.0f RPM", speed);
            if (isSpinning) {
                // speed - target, the same as the graph: - = too slow, + = too fast
                telemetry.addData("Speed error", "%+.0f RPM  (- = too slow)", speed - holding);
            }
            // The speed being held, only while spinning (this test drives the motor itself, so it tells the graph its
            // target). 0 = not spinning: no error graph.
            launcher.addSpeedGraph(telemetry, isSpinning && directMotor != null ? holding : 0.0);
            telemetry.addData("Loop time", "%.0f ms", loopMs);
            if (directMotor != null) {
                // Not changing when you turn the flywheel BY HAND (motor off)? The hub gets nothing from the encoder:
                // check the cable, the port (same number as the motor port), or try another cable
                telemetry.addData("Encoder position", "%d ticks  (turn the wheel by hand: must change)",
                        directMotor.getCurrentPosition());
            }
            telemetry.addLine();
            telemetry.addData("Last shot", lastShot);
            telemetry.addLine();

            telemetry.addLine("--- Subsystem Telemetry ---");
            launcher.addTelemetry(telemetry);
            intake.addTelemetry(telemetry);
            if (directMotor != null) {
                telemetry.addData("Motor Current", "%.2f Amps", directMotor.getCurrent(CurrentUnit.AMPS));
            }
            telemetry.update();
        }

        coast();
        launcher.stop();
        intake.stop();
        hubs.useNormalReads();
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

    /**
     * The hub holds this speed (RPM) with our gains. The gains and the speed are only sent when they changed: every
     * message to the hub takes a few milliseconds and makes the loop slower.
     */
    private void holdSpeed(double rpm) {
        if (directMotor.getMode() != DcMotor.RunMode.RUN_USING_ENCODER) {
            directMotor.setMode(DcMotor.RunMode.RUN_USING_ENCODER);
            sentTicksPerSecond = Double.NaN;   // new mode: send the speed again
        }
        if (sentGains == null || !Arrays.equals(sentGains, gains)) {
            directMotor.setVelocityPIDFCoefficients(gains[0], gains[1], gains[2], gains[3]);
            sentGains = gains.clone();
        }
        double ticksPerSecond = rpm * Launcher.ENCODER_TICKS_PER_REV / 60.0;  // the hub works in ticks per second
        if (ticksPerSecond != sentTicksPerSecond) {
            directMotor.setVelocity(ticksPerSecond);
            sentTicksPerSecond = ticksPerSecond;
        }
    }

    /** Stop holding a speed: plain power 0, so the flywheel coasts down instead of braking hard. */
    private void coast() {
        if (directMotor == null) {
            return;
        }
        directMotor.setPower(0.0);
        sentTicksPerSecond = Double.NaN;   // the speed must be sent again next time it spins
        if (directMotor.getMode() != DcMotor.RunMode.RUN_WITHOUT_ENCODER) {
            directMotor.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
        }
    }

    private String gainText() {
        return String.format("P %s  I %s  D %s  F %s", trim(gains[0]), trim(gains[1]), trim(gains[2]), trim(gains[3]));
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
