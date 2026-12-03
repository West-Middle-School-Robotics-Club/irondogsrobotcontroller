package org.firstinspires.ftc.teamcode.opmodes.archive;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.Disabled;

import org.firstinspires.ftc.teamcode.opmodes.auto.BasicAuton;
import org.firstinspires.ftc.teamcode.opmodes.auto.timed.TimedAuton;

/**
 * Timed Auton for RED, FAR start, FRONT spot (tile B1, BACK touching the AUDIENCE wall, FRONT facing the FAR wall).
 * All the code (and the times) are in TimedAuton; this file only picks the route and the spot.
 * After AUTO, "Main TeleOp RED" is queued up automatically.
 */
// ARCHIVED 12/2 (not used now) and hidden on the Driver Station. To use it: delete the @Disabled line below, then build and deploy.
@Disabled
@Autonomous(name = "Timed Auton Red Far Front", group = "Timed Auton", preselectTeleOp = "Main TeleOp RED")
public class TimedAutonRedFarFront extends TimedAuton {

    @Override
    protected BasicAuton.Route route() {
        return BasicAuton.Route.FAR;
    }

    @Override
    protected Spot spot() {
        return Spot.FRONT;
    }
}
