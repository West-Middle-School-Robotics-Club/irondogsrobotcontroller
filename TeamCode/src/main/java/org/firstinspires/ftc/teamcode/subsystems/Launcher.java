package org.firstinspires.ftc.teamcode.subsystems;

import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorEx;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.HardwareMap;
import com.qualcomm.robotcore.hardware.Servo;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.external.Telemetry;
import org.firstinspires.ftc.robotcore.external.navigation.CurrentUnit;

/**
 * Launcher subsystem: scores game elements using a flywheel launcher (issue #5).
 *
 * Used by BOTH TeleOp and Autonomous. This class doesn't know where its
 * commands come from: TeleOp gets them from the gamepad, Autonomous gets them from code.
 *
 * Hardware:
 *   launcherMotor  Flywheel motor: goBILDA 5203 Series Yellow Jacket Motor (DcMotorEx)
 *                  on Expansion Hub (decision 009).
 *                  Config name: "launcherMotor" in Driver Station config.
 *   launcherTriggerServo  POSITIONAL servo that works as a GATE in front of the flywheel (decisions 024, 029).
 *                  REST = in the way, so balls can't reach the flywheel. FIRE = moved clear, so the
 *                  water wheel (Intake) can feed balls through. The operator holds Y to launch.
 *                  Config type: "Servo". The servo itself must be in SERVO mode (not continuous): FIRE is
 *                  TRIGGER_FIRE_POSITION (0.23). Missing = OFFLINE, no crash.
 *
 * Speed control, two ways (USE_VELOCITY_CONTROL picks):
 *   false = fixed POWER (decision 032): RUN_WITHOUT_ENCODER at DEFAULT_SPIN_POWER. Simple, but the flywheel
 *           spins slower on a tired battery and right after each ball.
 *   true  = steady SPEED (decision 071): the hub holds TARGET_RPM with its PIDF controller, using the encoder.
 *           Same speed every shot, whatever the battery. Needs the encoder working and the gains tuned.
 * Either way the encoder is read so isReady() and telemetry can show the real speed, in RPM (turns per minute)
 * of the motor shaft.
 */
public class Launcher {

    // Config name (decision 009, hardware-config.md). Must match Driver Station config.
    public static final String FLYWHEEL_NAME = "launcherMotor";
    public static final String TRIGGER_SERVO_NAME = "launcherTriggerServo";

    // Trigger (gate) servo. It must be in SERVO mode (set with the servo programmer), NOT continuous mode.
    // Note 11/30: it was in continuous mode by mistake. Then a position means a SPEED, not an angle, so REST and FIRE
    // both kept the servo turning into its stops: it stalled and got hot. Now in servo mode: a position = an angle.
    //
    // Position 0.0 to 1.0 = TRIGGER_SERVO_RANGE_DEGREES of swing. A goBILDA 2000 series servo in servo mode swings
    // 300 degrees over 500-2500 us; the SDK sends 600-2400 us for 0.0-1.0, so 0.0 to 1.0 = 270 degrees.
    // TODO(#5): confirm the servo model. Another servo = another range (check its spec sheet).
    public static final double TRIGGER_SERVO_RANGE_DEGREES = 270.0;
    // REST blocks the ball path. Found with "Trigger Servo Test" (dpad up / down).
    // Note 11/30: 0.21, found in servo mode (0.2 before was set while the servo was in continuous mode).
    // Note 12/1: 0.16 (team, goBILDA torque servo 2000-0025-0002).
    public static final double TRIGGER_REST_POSITION = 0.16;
    // FIRE opens the ball path. Found with "Trigger Servo Test" (right stick or dpad left / right).
    // Note 11/30: 0.397 (REST 0.21 + 50.5 degrees), was a 45 degree starting guess.
    // Note 12/1: a plain position again, 0.23 (team). That is about 19 degrees from REST (0.07 x 270).
    public static final double TRIGGER_FIRE_POSITION = 0.24;

    // Flywheel power (0 to 1), decision 032. Only used if USE_VELOCITY_CONTROL = false (Launcher Tuning has no power mode since 12/2).
    public static final double DEFAULT_SPIN_POWER = 0.68;
    // Note 11/8: 1.0 after testing. Was 0.45 on 11/7 (decision 041) and 0.8 on 11/6.
    // Note 11/6: tuned to 0.8, needs to be checked again once we are actually able to launch a ball
    // Note 11/14: tuned to 0.7 after noticing consistent overshooting in our competition matches
    // Note 11/15: tuned to 0.83 after further testing and finding the sweet spot arc
    // TODO(#5): confirm on the robot. true = the flywheel spins the right way with REVERSE set.
    public static final boolean MOTOR_REVERSED = true;

    // Encoder ticks per turn of the motor's output shaft, to turn the encoder reading into RPM.
    // It depends on the motor's gearbox (goBILDA 5203 Yellow Jacket, the RPM is on its label):
    //   6000 RPM (1:1) = 28.0    1620 RPM (3.7:1) = 103.8    1150 RPM (5.2:1) = 145.1    435 RPM (13.7:1) = 384.5
    // Checked 11/23: the flywheel motor is a 5203-2402-0001 = 6000 RPM, no gearbox (1:1), so 28.0.
    public static final double ENCODER_TICKS_PER_REV = 28.0;

    // The flywheel counts as READY once it spins at least this fast (RPM). About 95% of TARGET_RPM.
    // Note 11/26: 3040 = 95% of 3200. Was a 2000 placeholder. Change it together with TARGET_RPM.
    // Note 11/29: 2755 (team). 95% of 2900 at first; the target is now 2800, so 2755 is about 98% of it.
    public static final double READY_RPM = 2950.0;

    // Steady speed (decision 071). Tuned in "Launcher Tuning" (tuning guide, Launcher section).
    // false = back to fixed power (DEFAULT_SPIN_POWER), e.g. if the flywheel encoder stops working.
    // Note 11/26: switched ON after tuning. The flywheel encoder cable needed its A and B wires swapped first:
    // a backwards encoder makes P push the speed ABOVE the target.
    public static final boolean USE_VELOCITY_CONTROL = true;
    // The speed the hub holds (RPM). Note 11/26: 3200 = about what 70% power gave (3171-3214).
    // Landings looked consistent by eye; TODO(#5): hit-rate test on the field (Sunday 11/29).
    // Shots short with the speed steady? Raise this and READY_RPM with it.
    // Note 11/29: tried 2900 and 3400 the same day; now 2800 (team, with P 30 and F 15.5).
    public static final double TARGET_RPM = 3100.0;
    // The hub's PIDF gains for speed. F = the power needed for the speed, P brings the speed back after a shot,
    // I fixes an error that stays, D damps wobble.
    public static final double VELOCITY_P = 35.0;
    public static final double VELOCITY_I = 0.0;
    public static final double VELOCITY_D = 0.0;
    public static final double VELOCITY_F = 15.2;

    // AUTON ONLY (decision 081): Shoot Auton holds its own speed with its own gains (spinUpAuton()), so the auton
    // shot can be tuned without changing TeleOp. TeleOp keeps TARGET_RPM and the VELOCITY_ gains above.
    // Note 12/3: 3000 RPM, P 35, I 0, D 0, F 14.6 (team).
    public static final double AUTON_TARGET_RPM = 3000.0;
    public static final double AUTON_VELOCITY_P = 35.0;
    public static final double AUTON_VELOCITY_I = 0.0;
    public static final double AUTON_VELOCITY_D = 0.0;
    public static final double AUTON_VELOCITY_F = 14.6;

    // SLOW STEP (11/29): while the operator holds the button (Main TeleOp: gamepad 2 RIGHT TRIGGER; Launcher Tuning:
    // gamepad 1 RIGHT TRIGGER), the flywheel holds this speed instead; let go = back to its normal speed.
    // A step down and back up, to see how the speed control reacts. Careful: to slow down this fast the hub pushes
    // the motor BACKWARDS (hard braking), unlike stop(), which only cuts the power and lets it coast.
    public static final double SLOW_STEP_RPM = 500.0;

    // Speed ERROR graph on the Driver Station (addSpeedGraph): speed minus target, one bar per GRAPH_SAMPLE_S,
    // GRAPH_SAMPLES bars, so the line shows the last GRAPH_SAMPLES x GRAPH_SAMPLE_S seconds (30 x 0.1 = 3 s).
    // Newest bar on the right. Middle = on target, lower = too slow.
    public static final int GRAPH_SAMPLES = 30;
    public static final double GRAPH_SAMPLE_S = 0.1;
    // The graph is at least this many RPM tall (half above 0, half below), so the small speed jitter (about 40 RPM)
    // doesn't look like big jumps.
    public static final double GRAPH_MIN_SPAN_RPM = 300.0;

    private final DcMotorEx launcherMotor;
    private final Servo launcherTriggerServo;  // null if not in the Driver Station config
    private boolean triggerFired = false;
    private double targetPower = 0.0;
    private boolean velocityMode = false;   // true while holding a speed (spinAtRpm)
    private double targetRpm = 0.0;
    private boolean autonGains = false;     // true once spinUpAuton() gave the hub the AUTON_ gains
    // The motor's run mode, remembered here so we don't ask the hub every loop (each question takes a few ms)
    private DcMotor.RunMode motorMode = DcMotor.RunMode.RUN_WITHOUT_ENCODER;

    // Speed error graph: the last GRAPH_SAMPLES errors (speed - target), oldest first once full (a ring: graphNext is
    // where the next one goes)
    private final double[] graphError = new double[GRAPH_SAMPLES];
    private int graphCount = 0;
    private int graphNext = 0;
    private final ElapsedTime graphTimer = new ElapsedTime();
    private static final char[] GRAPH_BARS = {'▁', '▂', '▃', '▄', '▅', '▆', '▇', '█'};  // low to high

    public Launcher(HardwareMap hardwareMap) {
        DcMotorEx motor;
        try {
            motor = hardwareMap.get(DcMotorEx.class, FLYWHEEL_NAME);
            motor.setDirection(MOTOR_REVERSED ? DcMotorSimple.Direction.REVERSE : DcMotorSimple.Direction.FORWARD);
            motor.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
            motor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.FLOAT);
            motor.setPower(0.0);
            if (USE_VELOCITY_CONTROL) {
                // Give the hub our gains now (nothing moves). Launcher Tuning starts from these too.
                motor.setVelocityPIDFCoefficients(VELOCITY_P, VELOCITY_I, VELOCITY_D, VELOCITY_F);
            }
        } catch (Exception e) {
            motor = null;
        }
        launcherMotor = motor;

        launcherTriggerServo = hardwareMap.tryGet(Servo.class, TRIGGER_SERVO_NAME);
        // We do NOT move the trigger here. INIT must not move anything (game rule G304.H).
    }

    /**
     * Start the flywheel for shooting: steady TARGET_RPM if USE_VELOCITY_CONTROL is on, otherwise DEFAULT_SPIN_POWER.
     * Main TeleOp uses this one. Autons use spinUpAuton().
     */
    public void spinUp() {
        if (USE_VELOCITY_CONTROL) {
            if (autonGains) {
                setGains(VELOCITY_P, VELOCITY_I, VELOCITY_D, VELOCITY_F);   // back to the TeleOp gains
                autonGains = false;
            }
            spinAtRpm(TARGET_RPM);
        } else {
            spinUp(DEFAULT_SPIN_POWER);
        }
    }

    /**
     * Start the flywheel for an AUTON shot (decision 081): steady AUTON_TARGET_RPM with the AUTON_ gains.
     * If USE_VELOCITY_CONTROL is off, the same DEFAULT_SPIN_POWER as TeleOp.
     */
    public void spinUpAuton() {
        if (USE_VELOCITY_CONTROL) {
            if (!autonGains) {
                setGains(AUTON_VELOCITY_P, AUTON_VELOCITY_I, AUTON_VELOCITY_D, AUTON_VELOCITY_F);
                autonGains = true;
            }
            spinAtRpm(AUTON_TARGET_RPM);
        } else {
            spinUp(DEFAULT_SPIN_POWER);
        }
    }

    /** Spin the launcher at a specific POWER (-1.0 to 1.0), no speed control. */
    public void spinUp(double power) {
        velocityMode = false;
        targetPower = power;
        if (launcherMotor != null) {
            setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
            launcherMotor.setPower(power);
        }
    }

    /** Hold a steady speed (RPM) with the hub's PIDF controller and the encoder (decision 071). */
    public void spinAtRpm(double rpm) {
        velocityMode = true;
        targetRpm = rpm;
        if (launcherMotor != null) {
            setMode(DcMotor.RunMode.RUN_USING_ENCODER);
            // The hub works in ticks per second: RPM / 60 seconds x ticks per turn
            launcherMotor.setVelocity(rpm / 60.0 * ENCODER_TICKS_PER_REV);
        }
    }

    /** Give the hub new PIDF gains for holding a speed. */
    private void setGains(double p, double i, double d, double f) {
        if (launcherMotor != null) {
            launcherMotor.setVelocityPIDFCoefficients(p, i, d, f);
        }
    }

    /** Change the motor's run mode, only if it isn't in that mode already (by what we remember: no hub reading). */
    private void setMode(DcMotor.RunMode mode) {
        if (motorMode != mode) {
            launcherMotor.setMode(mode);
            motorMode = mode;
        }
    }

    /** The speed being held (RPM), 0 if running on plain power (not holding a speed). */
    public double getTargetRpm() {
        return velocityMode ? targetRpm : 0.0;
    }

    /** Set launcher motor power directly. */
    public void setPower(double power) {
        spinUp(power);
    }

    /** Target power set on the launcher motor. */
    public double getPower() {
        return launcherMotor != null ? launcherMotor.getPower() : targetPower;
    }

    /** Current flywheel speed in RPM (turns per minute), 0.0 if offline. Negative = spinning backwards. */
    public double getRpm() {
        if (launcherMotor != null) {
            try {
                // The hub measures ticks per second; 60 seconds per minute, ENCODER_TICKS_PER_REV ticks per turn
                return launcherMotor.getVelocity() * 60.0 / ENCODER_TICKS_PER_REV;
            } catch (Exception e) {
                return 0.0;
            }
        }
        return 0.0;
    }

    /** Current drawn by the launcher motor in Amperes (0.0 if offline/error). */
    public double getCurrentAmps() {
        if (launcherMotor != null) {
            try {
                return launcherMotor.getCurrent(CurrentUnit.AMPS);
            } catch (Exception e) {
                return 0.0;
            }
        }
        return 0.0;
    }

    /**
     * Open the gate: move the trigger to FIRE, out of the ball path, so the water wheel can feed
     * balls into the flywheel. Best when isReady() is true. Call resetTrigger() to close it again.
     */
    public void fire() {
        setTrigger(true);
    }

    /** Close the gate: move the trigger back to REST, blocking the ball path. */
    public void resetTrigger() {
        setTrigger(false);
    }

    /** True if the trigger is at FIRE (gate open). */
    public boolean isTriggerFired() {
        return triggerFired;
    }

    private void setTrigger(boolean fire) {
        triggerFired = fire;
        if (launcherTriggerServo != null) {
            launcherTriggerServo.setPosition(fire ? TRIGGER_FIRE_POSITION : TRIGGER_REST_POSITION);
        }
    }

    /**
     * Stop the launcher flywheel. Back to plain power 0, so it COASTS to a stop (FLOAT). Holding a speed of 0
     * instead would make the hub brake the heavy flywheel hard.
     */
    public void stop() {
        spinUp(0.0);
    }

    /**
     * True when the flywheel is really up to speed: at least READY_RPM.
     * Power alone doesn't count, because a motor at full power is still slow for the first moment,
     * and slows down again right after each ball.
     */
    public boolean isReady() {
        if (launcherMotor == null) {
            return false;
        }
        return Math.abs(getRpm()) >= READY_RPM;
    }

    /** True if the launcher motor was found in the Driver Station configuration. */
    public boolean isConnected() {
        return launcherMotor != null;
    }

    /** Show this subsystem's status on the Driver Station (tests): the match lines + the encoder cable warning. */
    public void addTelemetry(Telemetry telemetry) {
        addMatchTelemetry(telemetry);
        if (launcherMotor != null
                && (velocityMode ? targetRpm > 0 : Math.abs(targetPower) > 0.2) && getRpm() == 0.0) {
            // Powered but EXACTLY 0: the hub isn't getting encoder pulses. The speed can't be measured.
            telemetry.addLine("  ⚠️ Speed 0 while powered: check the flywheel ENCODER cable (same port number as the motor)");
        }
    }

    /** The short version for Main TeleOp's match screen: status, speed, current, trigger. */
    public void addMatchTelemetry(Telemetry telemetry) {
        if (launcherMotor != null) {
            double rpm = getRpm();   // read once, used 3 times
            boolean ready = Math.abs(rpm) >= READY_RPM;
            boolean spinning = velocityMode ? targetRpm != 0 : targetPower != 0;
            telemetry.addData("Launcher Status", ready ? "READY" : (spinning ? "SPINNING UP (not ready)" : "STOPPED"));
            if (velocityMode) {
                telemetry.addData("Launcher Speed", "%.0f RPM (holding %.0f)", rpm, targetRpm);
            } else {
                telemetry.addData("Launcher Power", "%.2f", targetPower);
                telemetry.addData("Launcher Speed", "%.0f RPM", rpm);
            }
            telemetry.addData("Launcher Current", "%.2f A", getCurrentAmps());
        } else {
            telemetry.addData("Launcher", "OFFLINE (device '%s' not in DS config)", FLYWHEEL_NAME);
        }
        if (launcherTriggerServo != null) {
            telemetry.addData("Launcher trigger", triggerFired ? "FIRE (gate open)" : "rest (gate closed)");
        } else {
            telemetry.addData("Launcher trigger", "OFFLINE ('%s' not in DS config)", TRIGGER_SERVO_NAME);
        }
    }

    /** The SPEED ERROR graph, for the speed this class is holding (Main TeleOp). See addSpeedGraph(telemetry, targetRpm). */
    public void addSpeedGraph(Telemetry telemetry) {
        addSpeedGraph(telemetry, getTargetRpm());
    }

    /**
     * A live graph of the flywheel SPEED ERROR on the Driver Station: speed minus targetRpm. One line of bars, the newest
     * on the RIGHT, covering the last GRAPH_SAMPLES x GRAPH_SAMPLE_S seconds. Call it every loop (it adds a bar every
     * GRAPH_SAMPLE_S).
     *   Bars in the MIDDLE = on target.  LOWER bars = too slow (e.g. right after a ball).  HIGHER bars = too fast.
     * The graph always includes 0 (on target) and is at least GRAPH_MIN_SPAN_RPM tall (at least +-150), so the small
     * jitter (about 40 RPM) doesn't look like big jumps. The line under it says what the top and bottom mean.
     * targetRpm = 0 or less (not holding a speed, e.g. stopped or fixed power): no graph, just a line saying so.
     * Launcher Tuning passes its own target, because it drives the motor itself.
     */
    public void addSpeedGraph(Telemetry telemetry, double targetRpm) {
        if (launcherMotor == null) {
            return;
        }
        if (targetRpm <= 0) {
            graphCount = 0;   // start a fresh graph when a target is set again
            telemetry.addData("Speed error graph", "none: not holding a speed (no target)");
            return;
        }
        if (graphCount == 0 || graphTimer.seconds() >= GRAPH_SAMPLE_S) {
            graphTimer.reset();
            graphError[graphNext] = Math.abs(getRpm()) - targetRpm;   // + = too fast, - = too slow
            graphNext = (graphNext + 1) % GRAPH_SAMPLES;
            graphCount = Math.min(graphCount + 1, GRAPH_SAMPLES);
        }

        // Lowest and highest error on the graph
        int oldest = (graphNext - graphCount + GRAPH_SAMPLES) % GRAPH_SAMPLES;
        double low = Double.MAX_VALUE;
        double high = -Double.MAX_VALUE;
        for (int i = 0; i < graphCount; i++) {
            double error = graphError[(oldest + i) % GRAPH_SAMPLES];
            low = Math.min(low, error);
            high = Math.max(high, error);
        }
        // At least half of GRAPH_MIN_SPAN_RPM above AND below 0, so 0 (on target) is always on the graph
        double top = Math.max(high, GRAPH_MIN_SPAN_RPM / 2);
        double bottom = Math.min(low, -GRAPH_MIN_SPAN_RPM / 2);
        double span = top - bottom;

        StringBuilder bars = new StringBuilder();
        for (int i = 0; i < graphCount; i++) {
            double error = graphError[(oldest + i) % GRAPH_SAMPLES];
            int level = (int) Math.round((error - bottom) / span * (GRAPH_BARS.length - 1));
            bars.append(GRAPH_BARS[Math.max(0, Math.min(GRAPH_BARS.length - 1, level))]);
        }
        telemetry.addData("Speed error graph", bars.toString());
        telemetry.addData("  graph", "speed - target %.0f. Top %+.0f, bottom %+.0f RPM | last %.1f s: low %+.0f, high %+.0f",
                targetRpm, top, bottom, graphCount * GRAPH_SAMPLE_S, low, high);
    }
}
