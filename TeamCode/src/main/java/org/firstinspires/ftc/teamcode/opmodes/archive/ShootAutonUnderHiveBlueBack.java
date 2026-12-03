package org.firstinspires.ftc.teamcode.opmodes.archive;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.Disabled;

import org.firstinspires.ftc.teamcode.Alliance;
import org.firstinspires.ftc.teamcode.opmodes.auto.shoot.ShootAuton;

/**
 * Shoot Auton (under the HIVE) for BLUE, BACK: starts at the back center of tile D6, shoots, then parks between tiles F2 and F3.
 * All the code is in ShootAuton; this file only picks the alliance and the spot.
 * After AUTO, "Main TeleOp BLUE" is queued up automatically.
 */
// ARCHIVED 12/2 (not used now) and hidden on the Driver Station. To use it: delete the @Disabled line below, then build and deploy.
@Disabled
@Autonomous(name = "Shoot Auton Under Hive Blue Back", group = "Shoot Auton", preselectTeleOp = "Main TeleOp BLUE")
public class ShootAutonUnderHiveBlueBack extends ShootAuton {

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
        return ShootSpot.BACK;
    }

    @Override
    protected boolean underHive() {
        return true;
    }
}
