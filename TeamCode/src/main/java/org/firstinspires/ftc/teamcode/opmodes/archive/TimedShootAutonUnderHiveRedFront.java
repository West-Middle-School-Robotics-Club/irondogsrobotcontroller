package org.firstinspires.ftc.teamcode.opmodes.archive;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.Disabled;

import org.firstinspires.ftc.teamcode.opmodes.auto.shoot.ShootAuton;
import org.firstinspires.ftc.teamcode.opmodes.auto.timed.TimedShootAuton;

/**
 * Timed Shoot Auton (under the HIVE) for RED, FRONT: starts at the back center of tile C1, shoots, then parks (by time,
 * no sensors) between tiles A6 and A5. All the code and the times are in TimedShootAuton; this file only picks the spot.
 * After AUTO, "Main TeleOp RED" is queued up automatically.
 */
// ARCHIVED 12/2 (not used now) and hidden on the Driver Station. To use it: delete the @Disabled line below, then build and deploy.
@Disabled
@Autonomous(name = "Timed Shoot Under Hive Red Front", group = "Timed Shoot Auton", preselectTeleOp = "Main TeleOp RED")
public class TimedShootAutonUnderHiveRedFront extends TimedShootAuton {

    @Override
    protected ShootAuton.ShootSpot shootSpot() {
        return ShootAuton.ShootSpot.FRONT;
    }

    @Override
    protected boolean underHive() {
        return true;
    }
}
