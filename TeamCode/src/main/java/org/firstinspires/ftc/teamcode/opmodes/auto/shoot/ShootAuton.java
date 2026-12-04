package org.firstinspires.ftc.teamcode.opmodes.auto.shoot;

import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.robotcore.external.navigation.Pose2D;
import org.firstinspires.ftc.teamcode.Robot;
import org.firstinspires.ftc.teamcode.opmodes.auto.main.MainAuton;
import org.firstinspires.ftc.teamcode.opmodes.teleop.MainTeleOp;
import org.firstinspires.ftc.teamcode.subsystems.Odometry;

/**
 * SHOOT AUTON (decision 069: its own "Shoot Auton" group on the Driver Station): it SHOOTS its pre-loaded balls first,
 * then drives to PARK near the LOADING ZONE.
 *
 * Setup: the robot's BACK touches the wall at the back center of tile C1 (RED), right in front of the HIVE. BLUE is the
 * same turned 180 degrees (D6). Wherever you put it is (0, 0, 0): the moves are robot moves, +X = forward, +Y = LEFT
 * (-Y = right), the same for RED and BLUE (Blue = Red turned 180 degrees).
 *
 *   1. Shoot where it starts: flywheel ON, wait FLYWHEEL_SPIN_UP_S (gate closed), open the gate (trigger to FIRE),
 *      wait GATE_OPEN_WAIT_S, THEN intake + water wheel ON, and HOLD the gate open for SHOOT_TIME_S so the water wheel feeds the balls through
 *      (lights PURPLE, like Main TeleOp). Then everything OFF, the gate closed and the lights back to the alliance color.
 *   2. Drive one of four PARK paths, measured by the team (every one ends near the LOADING ZONE):
 *        SHOOT_PARK_FRONT_PATH / SHOOT_PARK_BACK_PATH:  left to the B column, forward, then left again.
 *        SHOOT_HIVE_FRONT_PATH / SHOOT_HIVE_BACK_PATH:  the alternate route under the HIVE, almost straight forward.
 *      FRONT parks between tiles A6 and A5 (BLUE F1 and F2), BACK between A5 and A4 (BLUE F2 and F3), like Main Auton.
 *
 * The driving is Main Auton's / Basic Auton's (same gains, start delay, lights, STOP_BY_S). The new parts are the paths,
 * the shooting (in atWaypoint() at the first waypoint, the start itself) and a shorter pause after each waypoint
 * (SHOOT_WAYPOINT_PAUSE_S, 1 s; Main Auton uses WAYPOINT_PAUSE_S).
 * The turret is NOT moved: it shoots wherever the turret already points (forward, if it was left at home).
 *
 * TIME: everything stops at STOP_BY_S (28 s). If the lights end YELLOW, it ran out of time before PARK: shorten
 * SHOOT_TIME_S, FLYWHEEL_SPIN_UP_S or SHOOT_WAYPOINT_PAUSE_S.
 */
public abstract class ShootAuton extends MainAuton {

    /** Which PARK tiles (decision 076): FRONT = closer to the corner of the field, BACK = the other one. */
    public enum ShootSpot { FRONT, BACK }

    // PARK paths, relative to the start (C1 / D6, back center), measured by the team 12/1. Tune on the robot.
    static final Pose2D[] SHOOT_PARK_FRONT_PATH = {
            pose(2, 24, 0),     // 24 in left (into the B column), 2 in forward
            pose(112, 24, 0),   // the long drive
            pose(112, 46, 0),   // PARK: 22 in more to the left
    };
    static final Pose2D[] SHOOT_PARK_BACK_PATH = {
            pose(2, 24, 0),     // 24 in left (into the B column), 2 in forward
            pose(81, 24, 0),    // the long drive
            pose(83, 46, 0),    // PARK
    };
    // The alternate route under the HIVE.
    static final Pose2D[] SHOOT_HIVE_FRONT_PATH = {
            pose(109, 0, 0),    // the long drive, under the HIVE
            pose(111, 48, 0),   // PARK
    };
    static final Pose2D[] SHOOT_HIVE_BACK_PATH = {
            pose(102, 0, 0),    // the long drive, under the HIVE
            pose(83, 48, 0),    // PARK
    };

    // Tune on the robot (tuning-guide.md has a row for each).
    public static final double FLYWHEEL_SPIN_UP_S = 3.0;       // flywheel ON this long before the gate opens (intake starts after)
    public static final double GATE_OPEN_WAIT_S = 0.5;         // gate open, intake still OFF, this long before the intake starts
    public static final double SHOOT_TIME_S = 5.0;             // gate HELD open this long: enough for all 4 balls to go through
    static final double SHOOT_WAYPOINT_PAUSE_S = 0.5;   // sit still this long after each waypoint (Main Auton: WAYPOINT_PAUSE_S)

    /** Each OpMode file picks FRONT or BACK. */
    protected abstract ShootSpot shootSpot();

    /** true = the alternate route under the HIVE. */
    protected boolean underHive() {
        return false;
    }

    /** The shooting happens at the first waypoint: the start itself. */
    private static final int SHOOT_WAYPOINT = 0;

    /** The start (shoot there), then the chosen PARK path. */
    @Override
    protected Pose2D[] path() {
        boolean front = shootSpot() == ShootSpot.FRONT;
        Pose2D[] park = underHive() ? (front ? SHOOT_HIVE_FRONT_PATH : SHOOT_HIVE_BACK_PATH)
                                    : (front ? SHOOT_PARK_FRONT_PATH : SHOOT_PARK_BACK_PATH);
        Pose2D[] path = new Pose2D[1 + park.length];
        path[0] = MAIN_START;   // we are already here: the first waypoint is reached at once, and we shoot
        System.arraycopy(park, 0, path, 1, park.length);
        return path;
    }

    /** Shoot Auton's own, shorter pause after each waypoint (Main Auton keeps WAYPOINT_PAUSE_S). */
    @Override
    protected double waypointPauseSeconds() {
        return SHOOT_WAYPOINT_PAUSE_S;
    }

    /** At the start: spin up, then HOLD the gate open for SHOOT_TIME_S so the water wheel feeds every ball through. */
    @Override
    protected void atWaypoint(int index, Robot robot, Odometry odometry, ElapsedTime autoTimer) {
        if (index != SHOOT_WAYPOINT) {
            return;
        }
        robot.launcher.spinUpAuton();   // auton speed and gains: Launcher.AUTON_TARGET_RPM (decision 081)

        // Step 1: gate CLOSED while the flywheel gets up to speed (intake and water wheel still OFF)
        ElapsedTime timer = new ElapsedTime();
        while (opModeIsActive() && autoTimer.seconds() < STOP_BY_S && timer.seconds() < FLYWHEEL_SPIN_UP_S) {
            robot.launcher.resetTrigger();
            odometry.update();
            showStatus("Flywheel spinning up (gate closed)", autoTimer, odometry, null);
        }

        // Step 2: open the gate FIRST and wait GATE_OPEN_WAIT_S, so the trigger is fully out of the way before any
        // ball moves. Lights PURPLE while shooting, the same color as Main TeleOp (decision 072).
        setLights(MainTeleOp.SHOOTING_COLOR);
        timer.reset();
        while (opModeIsActive() && autoTimer.seconds() < STOP_BY_S && timer.seconds() < GATE_OPEN_WAIT_S) {
            robot.launcher.fire();
            odometry.update();
            showStatus("Gate OPEN, intake starting soon", autoTimer, odometry, null);
        }

        // Step 3: THEN the intake + water wheel, with the gate HELD OPEN for SHOOT_TIME_S
        // (fire() every loop, so it stays at FIRE the whole time).
        robot.intake.in();
        robot.intake.waterWheelUp();
        timer.reset();
        while (opModeIsActive() && autoTimer.seconds() < STOP_BY_S && timer.seconds() < SHOOT_TIME_S) {
            robot.launcher.fire();
            odometry.update();
            showStatus(String.format("SHOOTING: gate held OPEN, %.1f s left", SHOOT_TIME_S - timer.seconds()),
                    autoTimer, odometry, null);
        }

        // Done shooting (or out of time): gate closed, everything OFF, then drive the PARK path
        robot.launcher.resetTrigger();
        setAllianceLights();             // done shooting: back to the alliance color for the drive
        robot.intake.stop();
        robot.launcher.stop();
    }
}
