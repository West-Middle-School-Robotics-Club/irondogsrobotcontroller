package org.firstinspires.ftc.teamcode.opmodes.archive;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.Disabled;

import org.firstinspires.ftc.teamcode.Alliance;
import org.firstinspires.ftc.teamcode.opmodes.auto.main.MainAuton;

/**
 * Main Auton for BLUE, FAR start, FRONT spot (tile E6, BACK touching the FAR wall, FRONT facing the AUDIENCE).
 * Drives MAIN_FAR_FRONT_PATH (the numbers are in MainAuton.java). RED and BLUE drive the same moves.
 * All the code is in MainAuton (and BasicAuton); this file only picks the alliance, the route and the spot.
 * After AUTO, "Main TeleOp BLUE" is queued up automatically.
 */
// ARCHIVED 12/2 (not used now) and hidden on the Driver Station. To use it: delete the @Disabled line below, then build and deploy.
@Disabled
@Autonomous(name = "Main Auton Blue Far Front", group = "Main Auton", preselectTeleOp = "Main TeleOp BLUE")
public class MainAutonBlueFarFront extends MainAuton {

    @Override
    protected Alliance alliance() {
        return Alliance.BLUE;
    }

    @Override
    protected Route route() {
        return Route.FAR;
    }

    @Override
    protected FarSpot farSpot() {
        return FarSpot.FRONT;
    }
}
