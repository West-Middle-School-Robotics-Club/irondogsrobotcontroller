# How Our Code Is Organized

Everything our team makes lives in `TeamCode/` (decisions 001 and 010):
- **Code:** `TeamCode/src/main/java/org/firstinspires/ftc/teamcode/`
- **Docs:** `TeamCode/docs/` (this file, `decisions.md`, `hardware-config.md`, `changes-made.md`, `portfolio/`, and `game/`: the BIOBUZZ rules summary)
We use **structured subsystems** (decision 006).

```
teamcode/
├── Alliance.java           ← RED or BLUE; the OpMode picks it (decision 022)
├── Robot.java              ← holds every subsystem
├── subsystems/             ← one class per mechanism; the ONLY code that touches hardware
│   ├── Camera.java         ← the Limelight. Not in Robot.java yet; see below
│   ├── Drivetrain.java
│   ├── FlowerFlipper.java  ← shakes the flower flipper servo back and forth (decision 024)
│   ├── Intake.java
│   ├── Launcher.java
│   ├── Light.java          ← one goBILDA RGB light (we have a left and a right). Not in Robot.java yet
│   ├── Odometry.java       ← the Pinpoint (X, Y, heading). Not in Robot.java yet; see below
│   ├── Power.java          ← battery voltage + hub current, shown on every test and Main TeleOp
│   └── Turret.java         ← turns the launcher + camera left/right. In Robot.java (OFFLINE if not configured)
└── opmodes/                ← what shows up on the Driver Station
    ├── teleop/
    │   ├── DriverControls.java ← the ONLY code that turns gamepad sticks into drive commands
    │   ├── OperatorControls.java ← the ONLY code that turns gamepad 2 buttons into mechanism commands (decision 029)
    │   ├── MainTeleOp.java     ← the match TeleOp (shared code, no @TeleOp of its own)
    │   ├── MainTeleOpRed.java  ← "Main TeleOp RED": picks Alliance.RED (decision 022)
    │   └── MainTeleOpBlue.java ← "Main TeleOp BLUE": picks Alliance.BLUE
    ├── auto/                   ← every AUTO, one folder per Driver Station group (decision 069)
    │   ├── BasicAuton.java     ← shared Pinpoint driving code (#22, decision 026). Its own 4 OpModes are in archive/ (060)
    │   ├── README.md           ← which AUTO to pick, and what to tune
    │   ├── main/               ← "Main Auton" group: Pinpoint, robot moves from a (0, 0, 0) start (060, 066, 068)
    │   │   ├── MainAuton.java  ← the shared code and ALL the paths (NEAR / FAR x BACK / FRONT / COMPETITION)
    │   │   └── MainAuton{Red,Blue}Near{Back,Front}.java ← 4 small files: "Main Auton Red Near Back", ... (the Far ones are in archive/, 079)
    │   ├── timed/              ← shared code only: no sensors, set power for a set time (054, 057, 069). All its OpModes are in archive/ (079)
    │   │   ├── TimedAuton.java ← the shared code and ALL the times (NEAR / FAR x BACK / FRONT / COMPETITION)
    │   │   └── TimedShootAuton.java ← Shoot Auton's shot + the park routes by time
    │   └── shoot/              ← "Shoot Auton" group: Main Auton FAR BACK that shoots first
    │       ├── ShootAuton.java
    │       └── ShootAuton{Red,Blue}{Front,Back}.java ← 4 small files: "Shoot Auton Red Front", ... (the Under Hive ones are in archive/, 079)
    ├── test/               ← test and tuning OpModes ("Tests" group). ALL HIDDEN with @Disabled (decision 052), Intake Test too since 11/13
        ├── AllianceCameraTest.java ← shared code for the red/blue camera tests (#7)
        ├── BlueCameraTest.java ← camera as BLUE: only tags 38-45 are targets
        ├── BrakeModeCheck.java
        ├── CameraTest.java ← check the Limelight sees AprilTags (#7)
        ├── EncoderModeToggle.java ← drive and switch encoder mode with Y (#11)
        ├── FlowerFlipperTest.java ← shake the flower flipper, find its positions
        ├── IntakeTest.java ← hold buttons to run the intake and water wheel (#4)
        ├── IntakeLauncherTest.java ← Intake Test + the launcher in one: check a ball goes in, up and out (#4, #5)
        ├── LightTest.java ← check the colors on both lights
        ├── PinpointTest.java
        ├── RedCameraTest.java ← camera as RED: only tags 30-37 are targets
        ├── LauncherTuning.java ← "Launcher Tuning": change the target speed and P, I, D, F live (#5, 071). Hidden (@Disabled) since 12/6: Main TeleOp Tuning replaces it
        ├── MainTeleOpTuning.java ← "Main TeleOp Tuning": the real Main TeleOp + live TARGET / P / I / D / F on gamepad 2 (#5, 082). Shown on the Driver Station
        ├── TriggerServoTest.java ← find the trigger gate's REST position and its FIRE angle (either way) live with the gamepad (#5)
        └── TurretTest.java ← turn the (continuous) turret with the dpad, learn the ELC encoder, calibrate (#31)
    └── archive/            ← old programs kept for reference, HIDDEN with @Disabled (decision 052)
        ├── BasicAutonRedNear.java / RedFar / BlueNear / BlueFar ← the old Basic Auton OpModes (field coordinates, 058, 060)
        ├── CompetitionAuton{Red,Blue}{Near,Far}.java ← the Competition BACKUPS "Auton Red / Blue Near / Far", frozen as run at the competition (069, archived 079)
        ├── MainAuton{Red,Blue}Far{Back,Front}.java ← Main Auton FAR (079)
        ├── ShootAutonUnderHive{Red,Blue}{Front,Back}.java ← Shoot Auton Under Hive (079)
        ├── TimedAuton{Red,Blue}{Near,Far}{Back,Front}.java ← Timed Auton (079)
        ├── TimedShootAuton{,UnderHive}{Red,Blue}{Front,Back}.java ← Timed Shoot (079)
        ├── manualDriver.java ← the team's first driving program (9/23)
        ├── TestDriveMotors.java ← test-only helper; never used by real robot code
        └── TurretServoRawTest.java ← the turret servo ALONE: joystick speed, no homing/limits (#31)
```

`Odometry`, `Camera` and `Light` are created directly by the OpModes that need them, not by `Robot.java` yet. If a device
is missing from the Driver Station config, `new Robot(hardwareMap)` would crash **every** OpMode. Once the Pinpoint
(issue #6), the Limelight (issue #7) and the lights are configured and tested on the robot, we'll add them
to `Robot.java` like the other subsystems. `Turret` is in `Robot.java` (decision 030): it shows OFFLINE instead of crashing
when its devices aren't in the config.

## The rules

1. **Only subsystems touch hardware.** Motors, servos and sensors are `private` inside their subsystem.
   OpModes call methods like `robot.drivetrain.drive(...)` or `robot.intake.in()`, never `motor.setPower(...)`.
2. **Every OpMode starts with `Robot robot = new Robot(hardwareMap);`.** See the example under "Adding a new OpMode".
3. **No magic numbers.** Config names, speeds and positions are named constants at the top of the subsystem,
   e.g. `FRONT_LEFT_DRIVE_NAME = "frontLeftDrive"`.
   The variable holding the device uses the same name as the config: `frontLeftDrive`.
   Every value the team tunes is listed in `TeamCode/docs/tuning-guide.md`: add a row when you add one.
4. **Every subsystem has `stop()` and `addTelemetry(telemetry)`**, so `Robot` can stop everything
   and show everything with one call.
5. **Config names match `TeamCode/docs/hardware-config.md`.**
6. **Subsystems never read the gamepad.** The same subsystem is used by TeleOp *and* Autonomous;
   only the OpMode knows where commands come from (sticks in TeleOp, code in Autonomous).
7. **Every TeleOp drives with `DriverControls`**: `DriverControls driver = new DriverControls();` before the loop, then `driver.drive(robot.drivetrain, gamepad1);` every loop. Don't read the drive
   sticks anywhere else. Autonomous skips `DriverControls` and calls `robot.drivetrain.drive(...)` directly.
   Mechanism buttons (gamepad 2, the operator) are read only in `OperatorControls` (decision 029).
8. **Test code stays in `opmodes/test/`.** Test and tuning OpModes (and their helpers) may break rules 1–7
   when a test needs to, for example by reading or changing motor settings directly. Real robot code
   (subsystems, `opmodes/teleop/`, `opmodes/auto/`) **never** uses anything from `opmodes/test/`, and we never
   add test-only methods to subsystems. That way test code can be deleted without touching real code.

## Directions (decision 007)

All of our code uses the same directions as the Pinpoint, Road Runner, Pedro Pathing and the FTC field:

| | Positive (+) means | Pinpoint value |
|---|---|---|
| **X / forward** | forward | `getPosX()` |
| **Y / left** | **left** | `getPosY()` |
| **Heading / turn** | **counter-clockwise** (turning left) | `getHeading()` |

The gamepad sticks are different (stick right = +X, stick forward = −Y).
**Only `DriverControls` flips the stick values.** Everything else, including subsystems and autonomous, uses the table above.

```
TeleOp:  gamepad → DriverControls → drivetrain.drive(forward, left, turn) → motors
Auto:    Pinpoint / path code ───→ drivetrain.drive(forward, left, turn) → motors
```

## Adding a new mechanism

1. Create `subsystems/YourThing.java`. Copy the shape of `Intake.java`.
2. Add its config names to `TeamCode/docs/hardware-config.md`.
3. Add it to `Robot.java` in the field, the constructor, `stop()` and `addTelemetry()`.
4. Call its methods from an OpMode.

## Adding a new OpMode

1. Make a new file in `opmodes/teleop/`, `opmodes/auto/` or `opmodes/test/`, following this pattern:
   ```java
   @TeleOp(name = "My TeleOp", group = "TeleOp")   // or @Autonomous(...)
   public class MyTeleOp extends LinearOpMode {
       @Override
       public void runOpMode() {
           Robot robot = new Robot(hardwareMap);          // 1. set up all the hardware
           DriverControls driver = new DriverControls();
           waitForStart();                                // 2. nothing moves before START
           while (opModeIsActive()) {                     // 3. loop: gamepads -> subsystems -> telemetry
               driver.drive(robot.drivetrain, gamepad1);
               robot.addTelemetry(telemetry);
               telemetry.update();
           }
           robot.stop();
       }
   }
   ```
   No motor code in the OpMode: hardware lives in the subsystems, sticks in `DriverControls`.
2. Pick a class name, and the `name` the Driver Station shows.
3. Build and deploy, then pick it on the Driver Station.

**Hidden OpModes (decision 052).** Test and archive OpModes have `@Disabled` above their `@TeleOp`, so the
Driver Station list only shows the competition programs. To use one: delete its `@Disabled` line, build and
deploy. Put it back before a competition. A new test OpMode gets `@Disabled` too once it's done.
