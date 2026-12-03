package org.firstinspires.ftc.teamcode.opmodes.archive;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.Disabled;

import org.firstinspires.ftc.teamcode.Alliance;
import org.firstinspires.ftc.teamcode.opmodes.auto.main.MainAuton;

/**
 * Main Auton for RED, FAR start, FRONT spot (tile B1, BACK touching the AUDIENCE wall, FRONT facing the FAR wall).
 * Drives MAIN_FAR_FRONT_PATH (the numbers are in MainAuton.java). RED and BLUE drive the same moves.
 * All the code is in MainAuton (and BasicAuton); this file only picks the alliance, the route and the spot.
 * After AUTO, "Main TeleOp RED" is queued up automatically.
 */
// ARCHIVED 12/2 (not used now) and hidden on the Driver Station. To use it: delete the @Disabled line below, then build and deploy.
@Disabled
@Autonomous(name = "Main Auton Red Far Front", group = "Main Auton", preselectTeleOp = "Main TeleOp RED")
public class MainAutonRedFarFront extends MainAuton {

    @Override
    protected Alliance alliance() {
        return Alliance.RED;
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
