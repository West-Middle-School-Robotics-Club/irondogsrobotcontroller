package org.firstinspires.ftc.teamcode.opmodes.auto.main;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

import org.firstinspires.ftc.teamcode.Alliance;

/**
 * Main Auton for BLUE, NEAR start, BACK spot (tile F1, BACK touching the BLUE wall, FRONT facing into the field).
 * Drives MAIN_NEAR_BACK_PATH (the numbers are in MainAuton.java). RED and BLUE drive the same moves.
 * All the code is in MainAuton (and BasicAuton); this file only picks the alliance, the route and the spot.
 * After AUTO, "Main TeleOp BLUE" is queued up automatically.
 */
// Driver Station name (decision 080): A = the FRONT spot, B = the BACK spot.
@Autonomous(name = "Blue Near B", group = "Main Auton", preselectTeleOp = "Main TeleOp BLUE")
public class MainAutonBlueNearBack extends MainAuton {

    @Override
    protected Alliance alliance() {
        return Alliance.BLUE;
    }

    @Override
    protected Route route() {
        return Route.NEAR;
    }

    @Override
    protected NearSpot nearSpot() {
        return NearSpot.BACK;
    }
}
