package org.firstinspires.ftc.teamcode.opmodes.archive;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.eventloop.opmode.Disabled;

import org.firstinspires.ftc.teamcode.opmodes.auto.shoot.ShootAuton;
import org.firstinspires.ftc.teamcode.opmodes.auto.timed.TimedShootAuton;

/**
 * Timed Shoot Auton (under the HIVE) for BLUE, BACK: starts at the back center of tile D6, shoots, then parks (by time,
 * no sensors) between tiles F2 and F3. All the code and the times are in TimedShootAuton; this file only picks the spot.
 * After AUTO, "Main TeleOp BLUE" is queued up automatically.
 */
// ARCHIVED 12/2 (not used now) and hidden on the Driver Station. To use it: delete the @Disabled line below, then build and deploy.
@Disabled
@Autonomous(name = "Timed Shoot Under Hive Blue Back", group = "Timed Shoot Auton", preselectTeleOp = "Main TeleOp BLUE")
public class TimedShootAutonUnderHiveBlueBack extends TimedShootAuton {

    @Override
    protected ShootAuton.ShootSpot shootSpot() {
        return ShootAuton.ShootSpot.BACK;
    }

    @Override
    protected boolean underHive() {
        return true;
    }
}
