package org.firstinspires.ftc.teamcode.opmodes.auto.shoot;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

import org.firstinspires.ftc.teamcode.Alliance;

/**
 * Shoot Auton (under the HIVE) for RED, BACK: starts at the back center of tile C1, shoots, then parks between tiles A5 and A4.
 * All the code is in ShootAuton; this file only picks the alliance and the spot.
 * After AUTO, "Main TeleOp RED" is queued up automatically.
 */
@Autonomous(name = "Shoot Auton Under Hive Red Back", group = "Shoot Auton", preselectTeleOp = "Main TeleOp RED")
public class ShootAutonUnderHiveRedBack extends ShootAuton {

    @Override
    protected Alliance alliance() {
        return Alliance.RED;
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
