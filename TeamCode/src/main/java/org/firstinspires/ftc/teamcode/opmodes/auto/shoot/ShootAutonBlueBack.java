package org.firstinspires.ftc.teamcode.opmodes.auto.shoot;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

import org.firstinspires.ftc.teamcode.Alliance;

/**
 * Shoot Auton for BLUE, BACK: starts at the back center of tile D6, shoots, then parks between tiles F2 and F3.
 * All the code is in ShootAuton; this file only picks the alliance and the spot.
 * After AUTO, "Main TeleOp BLUE" is queued up automatically.
 */
// Driver Station name (decision 080): A = the FRONT spot, B = the BACK spot.
@Autonomous(name = "Blue Shoot B", group = "Shoot Auton", preselectTeleOp = "Main TeleOp BLUE")
public class ShootAutonBlueBack extends ShootAuton {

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
}
