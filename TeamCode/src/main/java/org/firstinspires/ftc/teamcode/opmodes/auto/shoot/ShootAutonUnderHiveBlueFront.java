package org.firstinspires.ftc.teamcode.opmodes.auto.shoot;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.Disabled;

import org.firstinspires.ftc.teamcode.Alliance;

/**
 * Shoot Auton (under the HIVE) for BLUE, FRONT: starts at the back center of tile D6, shoots, then parks between tiles F1 and F2.
 * All the code is in ShootAuton; this file only picks the alliance and the spot.
 * After AUTO, "Main TeleOp BLUE" is queued up automatically.
 */
// Hidden on the Driver Station (12/2, to keep the list short). To use it: delete the @Disabled line below, then build and deploy.
@Disabled
@Autonomous(name = "Shoot Auton Under Hive Blue Front", group = "Shoot Auton", preselectTeleOp = "Main TeleOp BLUE")
public class ShootAutonUnderHiveBlueFront extends ShootAuton {

    @Override
    protected Alliance alliance() {
        return Alliance.BLUE;
    }

    @Override
    protected Route route() {
        return Route.FAR;
    }

    @Override
    protected ShootSpot shootSpot() {
        return ShootSpot.FRONT;
    }

    @Override
    protected boolean underHive() {
        return true;
    }
}
