package org.firstinspires.ftc.teamcode.subsystems;

import com.qualcomm.robotcore.hardware.CRServo;
import com.qualcomm.robotcore.hardware.DcMotor;
import com.qualcomm.robotcore.hardware.DcMotorSimple;
import com.qualcomm.robotcore.hardware.DigitalChannel;
import com.qualcomm.robotcore.hardware.HardwareMap;

import org.firstinspires.ftc.robotcore.external.Telemetry;

/**
 * Intake subsystem: picks up game elements and carries them to the launcher (issue #4).
 *
 * Used by BOTH TeleOp and Autonomous. This class doesn't know where its commands come from.
 *
 * Hardware (decision 024 names):
 *   intakeServo        CONTINUOUS servo: pulls game elements into the robot
 *   waterWheelMotor    MOTOR (goBILDA 5203-2402-0051 Yellow Jacket, 117 RPM, since 11/11, decision 056): the
 *                      "water wheel" (the team's name, from how it looks). Moves game elements up to the launcher.
 *                      It was a continuous servo (waterWheelServo) before; the motor is stronger and faster
 *   nectarDetectorLeftSwitch, nectarDetectorRightSwitch
 *                      goBILDA micro limit switches (bump lever), one on each side of the ball path.
 *                      A NECTAR (~3.6 in ball) is wide enough to press them; a POLLEN (~2.8 in) is not.
 *                      If EITHER switch is pressed, the NEXT ball to be launched is a NECTAR.
 *                      Use isNectarDetected(): it gives a plain true/false, already translated from the
 *                      switch's raw reading (set NECTAR_SWITCH_WIRING once, below).
 * (These names don't start with "intake": the team picked them, decision 028.)
 * The nectar detectors are switched OFF for now (NECTAR_DETECTOR_ENABLED = false, decision 065): isNectarDetected()
 * always says false, so nothing auto-fires and the lights never turn purple. The code is kept to turn back on later.
 *
 * Driver Station config types: "Continuous Rotation Servo" for the intake servo, the exact goBILDA 5203 type for the
 * water wheel motor, "Digital Device" for the switches.
 * A device that isn't in the config shows OFFLINE instead of crashing every OpMode.
 */
public class Intake {

    // Config names (decisions 009, 024). Must match the Driver Station robot configuration.
    public static final String INTAKE_SERVO_NAME = "intakeServo";
    public static final String WATER_WHEEL_MOTOR_NAME = "waterWheelMotor";
    public static final String NECTAR_LEFT_SWITCH_NAME = "nectarDetectorLeftSwitch";
    public static final String NECTAR_RIGHT_SWITCH_NAME = "nectarDetectorRightSwitch";

    /**
     * How a switch is wired. This tells the code how to read it, so nobody has to remember
     * whether "pressed" is true or false.
     *   NORMALLY_OPEN    pressing the lever CONNECTS the circuit (raw reading: pressed = false). Most common.
     *   NORMALLY_CLOSED  pressing the lever BREAKS the circuit   (raw reading: pressed = true)
     */
    public enum SwitchWiring { NORMALLY_OPEN, NORMALLY_CLOSED }

    // Are the nectar detector switches used? (decision 065) false = OFF everywhere: isNectarDetected() is always false,
    // so Main TeleOp doesn't auto-fire NECTARs or turn the lights purple, and no test does either.
    // Set true to turn them back on (everything below is kept as it was).
    public static final boolean NECTAR_DETECTOR_ENABLED = false;

    // TODO(#4): check with "Intake Test": press a lever and "Nectar left/right" must say PRESSED.
    // If it says PRESSED when NOT pressed, change this to the other wiring.
    // Note 11/6: said PRESSED when not pressed, so changed to NORMALLY_CLOSED
    public static final SwitchWiring NECTAR_SWITCH_WIRING = SwitchWiring.NORMALLY_CLOSED;

    // Speeds, from 0 to 1. TODO(#4): tune on the robot with "Intake Test".
    //Note 11/6: changed from 1.0 to 0.8 for intake and water wheel
    // Note 11/7: 0.65 (decision 041). Note 11/8: back to 1.0 after testing with Intake Test.
    public static final double INTAKE_SPEED = 1.0;
    // Water wheel MOTOR power (plain power, % of battery voltage). The 117 RPM motor at 1.0 is about twice as fast as
    // the old servo was, so this may need to come down. TODO(#4): tune with Intake Test (X = water wheel only).
    public static final double WATER_WHEEL_SPEED = 0.15;

    // TODO(#4): set to true if "in" / "waterWheelUp" spins the wrong way.
    // Note 11/7: Main TeleOp started with the intake system going OUT instead of IN, so both changed to true.
    public static final boolean INTAKE_REVERSED = true;
    // Note 11/11: new motor, direction NOT checked yet. Intake Test step 2: water wheel UP must move balls UP.
    public static final boolean WATER_WHEEL_REVERSED = true;

    private final CRServo intakeServo;        // null if not in the Driver Station config
    private final DcMotor waterWheelMotor;    // null if not in the Driver Station config
    private final DigitalChannel nectarDetectorLeftSwitch;   // null if not in the Driver Station config
    private final DigitalChannel nectarDetectorRightSwitch;  // null if not in the Driver Station config
    private double intakeSpeed = 0.0;
    private double waterWheelSpeed = 0.0;

    public Intake(HardwareMap hardwareMap) {
        intakeServo = hardwareMap.tryGet(CRServo.class, INTAKE_SERVO_NAME);
        waterWheelMotor = hardwareMap.tryGet(DcMotor.class, WATER_WHEEL_MOTOR_NAME);
        nectarDetectorLeftSwitch = hardwareMap.tryGet(DigitalChannel.class, NECTAR_LEFT_SWITCH_NAME);
        nectarDetectorRightSwitch = hardwareMap.tryGet(DigitalChannel.class, NECTAR_RIGHT_SWITCH_NAME);
        if (nectarDetectorLeftSwitch != null) {
            nectarDetectorLeftSwitch.setMode(DigitalChannel.Mode.INPUT);
        }
        if (nectarDetectorRightSwitch != null) {
            nectarDetectorRightSwitch.setMode(DigitalChannel.Mode.INPUT);
        }

        if (intakeServo != null) {
            intakeServo.setDirection(INTAKE_REVERSED ? DcMotorSimple.Direction.REVERSE : DcMotorSimple.Direction.FORWARD);
        }
        if (waterWheelMotor != null) {
            waterWheelMotor.setDirection(WATER_WHEEL_REVERSED ? DcMotorSimple.Direction.REVERSE : DcMotorSimple.Direction.FORWARD);
            // Plain power, like every motor on the robot (decision 055). The encoder isn't used.
            waterWheelMotor.setMode(DcMotor.RunMode.RUN_WITHOUT_ENCODER);
            // BRAKE: when stopped, the wheel holds still instead of being turned by the weight of the balls on it.
            waterWheelMotor.setZeroPowerBehavior(DcMotor.ZeroPowerBehavior.BRAKE);
        }
        // Nothing spins until the first command (game rule G304.H: INIT must not move).
    }

    /** Run the intake to pull game elements in. */
    public void in() {
        setIntakeSpeed(INTAKE_SPEED);
    }

    /** Run the intake backwards to push game elements out. */
    public void out() {
        setIntakeSpeed(-INTAKE_SPEED);
    }

    /** Run the water wheel to move game elements UP to the launcher. */
    public void waterWheelUp() {
        setWaterWheelSpeed(WATER_WHEEL_SPEED);
    }

    /** Run the water wheel backwards (DOWN), to clear a jam. */
    public void waterWheelDown() {
        setWaterWheelSpeed(-WATER_WHEEL_SPEED);
    }

    /** Run the intake at any speed, from -1 (full OUT) to +1 (full IN). in() and out() use INTAKE_SPEED. */
    public void runIntake(double speed) {
        setIntakeSpeed(Math.max(-1.0, Math.min(1.0, speed)));
    }

    /** Run the water wheel at any speed, from -1 (full DOWN) to +1 (full UP). waterWheelUp() and waterWheelDown() use WATER_WHEEL_SPEED. */
    public void runWaterWheel(double speed) {
        setWaterWheelSpeed(Math.max(-1.0, Math.min(1.0, speed)));
    }

    /** Stop only the intake (the water wheel keeps doing what it was doing). */
    public void stopIntake() {
        setIntakeSpeed(0.0);
    }

    /** Stop only the water wheel. */
    public void stopWaterWheel() {
        setWaterWheelSpeed(0.0);
    }

    /**
     * True when the NEXT ball to be launched is a NECTAR: either nectar detector switch is pressed.
     * Always false while NECTAR_DETECTOR_ENABLED is false (decision 065).
     */
    // Note 11/6, have noticed for nectars it only ever really presses one of the detector switches which is fine, but noting it down
    public boolean isNectarDetected() {
        if (!NECTAR_DETECTOR_ENABLED) {
            return false;
        }
        return isPressed(nectarDetectorLeftSwitch) || isPressed(nectarDetectorRightSwitch);
    }

    /** Turns a switch's raw reading into "pressed or not", using NECTAR_SWITCH_WIRING. A missing switch = not pressed. */
    private static boolean isPressed(DigitalChannel nectarSwitch) {
        if (nectarSwitch == null) {
            return false;
        }
        boolean rawReading = nectarSwitch.getState();
        // Normally open: pressed connects the line to ground, which reads false.
        return NECTAR_SWITCH_WIRING == SwitchWiring.NORMALLY_OPEN ? !rawReading : rawReading;
    }

    private static String switchStatus(DigitalChannel nectarSwitch, String name) {
        if (nectarSwitch == null) {
            return "OFFLINE ('" + name + "' not in DS config)";
        }
        return isPressed(nectarSwitch) ? "PRESSED" : "not pressed";
    }

    /** Stop the intake AND the water wheel. */
    public void stop() {
        setIntakeSpeed(0.0);
        setWaterWheelSpeed(0.0);
    }

    private void setIntakeSpeed(double speed) {
        intakeSpeed = speed;
        if (intakeServo != null) {
            intakeServo.setPower(speed);
        }
    }

    private void setWaterWheelSpeed(double speed) {
        waterWheelSpeed = speed;
        if (waterWheelMotor != null) {
            waterWheelMotor.setPower(speed);
        }
    }

    /** Show this subsystem's status on the Driver Station (tests): the match lines + the NECTAR detector details. */
    public void addTelemetry(Telemetry telemetry) {
        addMatchTelemetry(telemetry);
        if (!NECTAR_DETECTOR_ENABLED) {
            telemetry.addData("NECTAR detector", "OFF (NECTAR_DETECTOR_ENABLED = false)");
            return;
        }
        telemetry.addData("  Nectar left switch", switchStatus(nectarDetectorLeftSwitch, NECTAR_LEFT_SWITCH_NAME));
        telemetry.addData("  Nectar right switch", switchStatus(nectarDetectorRightSwitch, NECTAR_RIGHT_SWITCH_NAME));
    }

    /**
     * The short version for Main TeleOp's match screen: intake and water wheel speeds. "NECTAR detected" only shows
     * while the detectors are on (NECTAR_DETECTOR_ENABLED, decision 065), so it comes back by itself if they're
     * switched on again.
     */
    public void addMatchTelemetry(Telemetry telemetry) {
        telemetry.addData("Intake", intakeServo != null ? String.format("%.2f", intakeSpeed)
                : "OFFLINE ('" + INTAKE_SERVO_NAME + "' not in DS config)");
        telemetry.addData("Water wheel", waterWheelMotor != null ? String.format("%.2f", waterWheelSpeed)
                : "OFFLINE ('" + WATER_WHEEL_MOTOR_NAME + "' not in DS config)");
        if (NECTAR_DETECTOR_ENABLED) {
            telemetry.addData("NECTAR detected", isNectarDetected() ? "YES (next ball is a NECTAR)" : "no");
        }
    }
}
