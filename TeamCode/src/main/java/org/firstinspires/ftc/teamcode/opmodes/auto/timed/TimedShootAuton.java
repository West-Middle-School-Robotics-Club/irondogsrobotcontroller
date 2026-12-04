package org.firstinspires.ftc.teamcode.opmodes.auto.timed;

import com.qualcomm.robotcore.eventloop.opmode.LinearOpMode;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.Robot;
import org.firstinspires.ftc.teamcode.opmodes.auto.shoot.ShootAuton;

/**
 * TIMED SHOOT AUTON (decision 078): Shoot Auton with NO sensors. It SHOOTS its pre-loaded balls first, then PARKS near the
 * LOADING ZONE by driving for set times (no Pinpoint, no encoders, no lights), like Timed Auton. The coordinate version
 * (Shoot Auton) is slower, so this one is for when we want to be quick.
 *
 * Setup: the same as Shoot Auton: the robot's BACK touches the wall at the back center of tile C1 (RED, right in front
 * of the HIVE) or D6 (BLUE). RED and BLUE drive the SAME moves (Blue = Red turned 180 degrees).
 *
 *   1. Shoot where it starts: flywheel ON, wait FLYWHEEL_SPIN_UP_S (gate closed), open the gate, wait GATE_OPEN_WAIT_S,
 *      THEN intake + water wheel ON, and HOLD the gate open for SHOOT_TIME_S (the same numbers as Shoot Auton:
 *      ShootAuton.FLYWHEEL_SPIN_UP_S, GATE_OPEN_WAIT_S and SHOOT_TIME_S). Then OFF.
 *   2. Drive the PARK moves for the chosen spot, one after the other, with PAUSE_S between them:
 *        PARK  FRONT  left, forward, left            (Shoot Auton's SHOOT_PARK_FRONT_PATH)
 *        PARK  BACK   left, forward, left            (SHOOT_PARK_BACK_PATH)
 *        HIVE  FRONT  forward, left                  (SHOOT_HIVE_FRONT_PATH, under the HIVE)
 *        HIVE  BACK   forward, left, back            (SHOOT_HIVE_BACK_PATH, under the HIVE)
 *
 * The times below are ESTIMATES (12/1, re-done 12/2 for the new Shoot Auton numbers) from the Shoot Auton distances, NOT tested yet: forward = 15.5 in/s x seconds
 * + 7.5 in of coasting, sideways = 11 in/s x seconds + 3 in (the same numbers as Timed Auton). Straight moves only,
 * so a diagonal piece of the coordinate path is added into the move before or after it. Tune on the robot with a
 * charged battery: new time = old time x goal / measured (tuning-guide.md has a row for each).
 */
public abstract class TimedShootAuton extends LinearOpMode {

    // ---- PARK, FRONT (goal: left 24, forward 112, left 21) ----
    static final double SHOOT_PARK_FRONT_LEFT_1_S = 1.9;
    static final double SHOOT_PARK_FRONT_FORWARD_S = 6.75;
    static final double SHOOT_PARK_FRONT_LEFT_2_S = 1.65;

    // ---- PARK, BACK (goal: left 24, forward 83, left 21) ----
    static final double SHOOT_PARK_BACK_LEFT_1_S = 1.9;
    static final double SHOOT_PARK_BACK_FORWARD_S = 4.85;
    static final double SHOOT_PARK_BACK_LEFT_2_S = 1.65;

    // ---- HIVE, FRONT (goal: forward 111, left 48) ----
    static final double SHOOT_HIVE_FRONT_FORWARD_S = 6.7;
    static final double SHOOT_HIVE_FRONT_LEFT_S = 4.1;

    // ---- HIVE, BACK (goal: forward 102, left 48, back 19) ----
    static final double SHOOT_HIVE_BACK_FORWARD_S = 6.1;
    static final double SHOOT_HIVE_BACK_LEFT_S = 4.1;
    static final double SHOOT_HIVE_BACK_BACK_S = 0.75;

    private Robot robot;

    /** FRONT or BACK. Each OpMode file picks one. */
    protected abstract ShootAuton.ShootSpot shootSpot();

    /** true = the alternate route under the HIVE. */
    protected boolean underHive() {
        return false;
    }

    @Override
    public void runOpMode() {
        // ---------- INIT: nothing moves (G304.H) ----------
        robot = new Robot(hardwareMap);
        robot.drivetrain.setEncoderSpeedControl(false);  // plain power, no encoders
        robot.drivetrain.setBrakeOnStop(true);           // stop when the power goes to 0 (decision 023)
        show("Ready: press START");

        waitForStart();
        robot.launcher.resetTrigger();   // START: trigger CLOSED (blocks the balls)

        // ---------- AUTO ----------
        hold(TimedAuton.START_DELAY_S);
        shoot();

        boolean front = shootSpot() == ShootAuton.ShootSpot.FRONT;
        double p = TimedAuton.DRIVE_POWER;
        if (underHive()) {
            if (front) {
                step("1 of 2: FORWARD under the HIVE", p, 0, SHOOT_HIVE_FRONT_FORWARD_S);
                step("2 of 2: LEFT (PARK)", 0, p, SHOOT_HIVE_FRONT_LEFT_S);
            } else {
                step("1 of 3: FORWARD under the HIVE", p, 0, SHOOT_HIVE_BACK_FORWARD_S);
                step("2 of 3: LEFT", 0, p, SHOOT_HIVE_BACK_LEFT_S);
                step("3 of 3: BACK (PARK)", -p, 0, SHOOT_HIVE_BACK_BACK_S);
            }
        } else {
            step("1 of 3: LEFT", 0, p, front ? SHOOT_PARK_FRONT_LEFT_1_S : SHOOT_PARK_BACK_LEFT_1_S);
            step("2 of 3: FORWARD", p, 0, front ? SHOOT_PARK_FRONT_FORWARD_S : SHOOT_PARK_BACK_FORWARD_S);
            step("3 of 3: LEFT (PARK)", 0, p, front ? SHOOT_PARK_FRONT_LEFT_2_S : SHOOT_PARK_BACK_LEFT_2_S);
        }
        show("Done");

        robot.stop();
    }

    /** Spin up with the gate closed, then HOLD the gate open so the water wheel feeds every ball through. */
    private void shoot() {
        show("SHOOTING");
        robot.launcher.spinUpAuton();   // auton speed and gains: Launcher.AUTON_TARGET_RPM (decision 081)

        ElapsedTime timer = new ElapsedTime();
        while (opModeIsActive() && timer.seconds() < ShootAuton.FLYWHEEL_SPIN_UP_S) {
            robot.launcher.resetTrigger();   // gate CLOSED while the flywheel gets up to speed
            idle();
        }
        timer.reset();
        while (opModeIsActive() && timer.seconds() < ShootAuton.GATE_OPEN_WAIT_S) {
            robot.launcher.fire();           // open the gate FIRST and give the trigger time to get out of the way
            idle();
        }
        robot.intake.in();                   // THEN start the intake + water wheel, so the balls only move
        robot.intake.waterWheelUp();         // once the path to the flywheel is clear
        timer.reset();
        while (opModeIsActive() && timer.seconds() < ShootAuton.SHOOT_TIME_S) {
            robot.launcher.fire();           // every loop, so the gate stays at FIRE the whole time
            idle();
        }

        robot.launcher.resetTrigger();       // done: gate closed, everything OFF
        robot.intake.stop();
        robot.launcher.stop();
        hold(TimedAuton.PAUSE_S);
    }

    /** Show the step, drive it (forward / left power for this many seconds), then sit still for PAUSE_S. */
    private void step(String label, double forward, double left, double seconds) {
        show(label);
        ElapsedTime timer = new ElapsedTime();
        robot.drivetrain.drive(forward, left, 0);
        while (opModeIsActive() && timer.seconds() < seconds) {
            idle();  // keep driving; STOP on the Driver Station ends the loop right away
        }
        robot.drivetrain.stop();
        hold(TimedAuton.PAUSE_S);
    }

    /** Sit still for this many seconds. */
    private void hold(double seconds) {
        ElapsedTime timer = new ElapsedTime();
        while (opModeIsActive() && timer.seconds() < seconds) {
            idle();
        }
    }

    /** One line on the Driver Station, so the drive team can see which step it is on. */
    private void show(String step) {
        telemetry.addData("TIMED SHOOT AUTON", "%s %s", underHive() ? "UNDER HIVE" : "PARK", shootSpot());
        telemetry.addData("Step", step);
        telemetry.update();
    }
}
