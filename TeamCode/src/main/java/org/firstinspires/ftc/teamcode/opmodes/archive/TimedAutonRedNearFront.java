package org.firstinspires.ftc.teamcode.opmodes.archive;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.Disabled;

import org.firstinspires.ftc.teamcode.opmodes.auto.BasicAuton;
import org.firstinspires.ftc.teamcode.opmodes.auto.timed.TimedAuton;

/**
 * Timed Auton for RED, NEAR start, FRONT spot (tile A6, BACK touching the RED wall, FRONT facing into the field).
 * All the code (and the times) are in TimedAuton; this file only picks the route and the spot.
 * After AUTO, "Main TeleOp RED" is queued up automatically.
 */
// ARCHIVED 12/2 (not used now) and hidden on the Driver Station. To use it: delete the @Disabled line below, then build and deploy.
@Disabled
@Autonomous(name = "Timed Auton Red Near Front", group = "Timed Auton", preselectTeleOp = "Main TeleOp RED")
public class TimedAutonRedNearFront extends TimedAuton {

    @Override
    protected BasicAuton.Route route() {
        return BasicAuton.Route.NEAR;
    }

    @Override
    protected Spot spot() {
        return Spot.FRONT;
    }
}
