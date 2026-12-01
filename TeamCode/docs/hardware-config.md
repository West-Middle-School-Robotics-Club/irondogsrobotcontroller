# Hardware Configuration

The names in the **Driver Station robot configuration** must match the names in our code **exactly**, including capital letters.
If a name doesn't match, the OpMode crashes on INIT with an error like `Unable to find a hardware device with name "frontLeftDrive"`.

**Changing a name?** Update all three places: the Driver Station config, the constant in the subsystem class, and this table.

🖨️ **Printable hardware map:** `TeamCode/docs/worksheets/hardware-map.pdf` is one page listing every device by subsystem, with blanks for the hub and port. Regenerate it with `make_hardware_map.py` when hardware changes.

⚠️ **Ports below are as wired on 2026-11-05 and are still being checked on the robot.** They may change. Items marked **check** need a test to see which channel the code should use.

## Naming rules (decisions 009, 024)

**Pattern: `<subsystem><Job><Type>`**, in camelCase.
1. **Starts with the subsystem's name** (`intake`, `launcher`, `turret`, `flowerFlipper`), so you can tell which class owns it
2. **The job in the middle**, when it helps say what the part does (`Trigger`, `Rotate`, `Hood`, `Forward`)
3. **Ends with the device type**: `Motor`, `Servo`, `Encoder`, `Switch`, `Light`. You can see which `hardwareMap.get(...)` type to use

| Kind of hardware | Rule | Examples |
|---|---|---|
| **Mechanisms** | `<subsystem><Job><Type>` | `launcherTriggerServo`, `turretRotateServo`, `turretHomeSwitch`, `launcherMotor` |
| **Lights** | `<side>IndicatorLight` | `leftIndicatorLight`, `rightIndicatorLight` |
| **Exception: team names for intake parts** (decision 028) | The name the team uses for the part, still ending with the type | `waterWheelMotor` (was `waterWheelServo` until 11/11, decision 056), `nectarDetectorLeftSwitch`, `nectarDetectorRightSwitch` (all in `Intake`) |
| **Exception: drive motors** | `<position>Drive` ("Drive" already means motor, and Pedro's setup uses these) | `frontLeftDrive`, `frontRightDrive`, `backLeftDrive`, `backRightDrive` |
| **Exception: one-of-a-kind devices** | The standard name the SDK samples, Road Runner and Pedro Pathing use | `imu`, `pinpoint`, `limelight` |

- Name hardware by its **job**, not its port (`intakeServo`, not `servo2`).
- The **variable in code uses the same name** as the config name: `DcMotor frontLeftDrive = hardwareMap.get(DcMotor.class, "frontLeftDrive");`
- No spaces. Names are **case-sensitive**.
- Label the physical wires with the same name.

## Robot dimensions (measured 2026-11-03)

| Measurement | mm | inches | Used by |
|---|---|---|---|
| Total length (front to back) | 456.59 | 17.98 | Basic Auton start/park positions (`BasicAuton.ROBOT_LENGTH_IN`). ⚠️ Only 0.02 in under the 18 in starting size limit |
| Total width (left to right) | 406.19 | 15.99 | Basic Auton (`BasicAuton.ROBOT_WIDTH_IN`) |
| Wheelbase length (front wheel center to back wheel center) | 264.00 | 10.39 | Reference (Pedro Pathing, later) |
| Wheelbase width (left wheel center to right wheel center) | 336.93 | 13.26 | Reference (Pedro Pathing, later) |

**Still to measure (#21):** where each Pinpoint pod is, from the robot's center (`Odometry.X_POD_OFFSET_MM` / `Y_POD_OFFSET_MM`).

## Drivetrain (`subsystems/Drivetrain.java`)

| Config name | Device type | Hub / Port | Direction | Notes                     |
|---|---|---|---|---------------------------|
| `frontLeftDrive`  | Motor | Control Hub / motor 0 | REVERSE | Left side reversed (tested 9/23) |
| `backLeftDrive`   | Motor | Control Hub / motor 1 | REVERSE |                           |
| `frontRightDrive` | Motor | Expansion Hub / motor 0 | FORWARD | Bench bot (10/24)     |
| `backRightDrive`  | Motor | Expansion Hub / motor 1 | FORWARD | Bench bot (10/24) |

**Mecanum wheel layout:** looking down at the robot, the rollers on top of each wheel must form an **X**, every roller pointing toward the robot's center: front left `\`, front right `/`, back left `/`, back right `\`. If they form a diamond instead, strafing is reversed and the robot can't turn properly (found 11/6 on the new build). Fix by swapping the front and back wheels on each side, not in code.

Randy suggests keeping 2 motors per hub (left on control hub, and right on expansion hub) since the hubs have current limits, so this is just to be safe. 
Motor cabling (goBILDA): the motor has **3.5 mm bullet** power plugs → goBILDA adaptor **3801-0613-0100** (2-Pos JST VH to 3.5 mm bullet) → hub motor port.
Bullets aren't keyed: red to red, black to black, or the motor spins backwards. Encoder: 4-pin JST PH on the hub, black 4-pin 0.1" (TJC8) housing on the motor.

⚠️ **Set the correct motor type** for each drive motor in the Driver Station config (the exact goBILDA model / gear ratio, not a generic type).
In encoder speed control mode (`RUN_USING_ENCODER`) the SDK uses the configured motor type to know the motor's top speed. Since decision 055 we drive on plain power (`RUN_WITHOUT_ENCODER`), so this only matters if a test switches encoder mode back on, but keep the type right anyway.
A wrong type can make the robot much slower. Drive motor model / ratio: TBA

## Hubs

| Hub | Notes |
|---|---|
| Control Hub | Left drive motors (motors 0, 1), `launcherMotor` (motor 2), `waterWheelMotor` (motor 3), `imu` (I2C 0), Limelight (USB 3.0), `turretHoodServo` (servo 0, planned, not wired yet), `leftIndicatorLight` (servo 3), `turretHomeSwitch` (digital channel 1) |
| Expansion Hub | Right drive motors (motors 0, 1), `pinpoint` (I2C 3), `turretEncoder` (encoder port 2, decision 019), `turretRotateServo` (servo 0), `intakeServo` (servo 2), `launcherTriggerServo` (servo 4), `flowerFlipperServo` (servo 5), `rightIndicatorLight` (servo 3), `nectarDetectorLeftSwitch` (digital channel 1), `nectarDetectorRightSwitch` (digital channel 3). Connected by: REV JST PH **3-pin** Communication Cable (RS485 → RS485, REV-31-1417) + XT30 Extension Cable for power (REV-31-1392). Without the 3-pin cable the hub has power (LED blinks blue) but the Driver Station can't find its devices |

Each motor port has a matching **encoder port** with the same number. Ports on the Expansion Hub count from 0 again.

**Motor ports:** `waterWheelMotor` is on **Control Hub motor 3** (11/11). Expansion Hub motor 3 is the only free motor port left. Expansion Hub motor 2 must stay empty: its encoder port is `turretEncoder`. Expansion Hub servo 1 (the old `waterWheelServo`) is now free.

**Servo ports:** we use **7 servos** (`intakeServo`, `launcherTriggerServo`, `turretRotateServo`, `turretHoodServo`, `flowerFlipperServo`, `leftIndicatorLight`, `rightIndicatorLight`). Each hub has 6 servo ports, 12 in all. Check the **config type** for each: Continuous Rotation Servo for `intakeServo`, `waterWheelServo`, `turretRotateServo`; plain **Servo** for the rest.

## IMU

| Config name | Device type | Hub / Port | Notes |
|---|---|---|---|
| `imu` | Control Hub built-in IMU | Control Hub / I2C bus 0 | Default name. Heading for driving comes from the Pinpoint (decision 005) |

## Odometry (issue #6)

| Config name | Device type | Hub / Port | Notes |
|---|---|---|---|
| `pinpoint` | goBILDA Pinpoint Odometry Computer | Expansion Hub / I2C bus 3 (as wired 11/5, still being checked) | `subsystems/Odometry.java`. Pod type, offsets and directions are tuned with the Pinpoint Test OpMode (#6) |

## Intake (`subsystems/Intake.java`, issue #4)

| Config name | Device type | Hub / Port | Notes |
|---|---|---|---|
| `intakeServo` | Continuous Rotation Servo | Expansion Hub / servo port 2 | Pulls game elements in |
| `waterWheelMotor` | Motor, **goBILDA 5203-2402-0051** Yellow Jacket (117 RPM, 50.9:1). Pick that exact goBILDA type in the config | Control Hub / motor port 3 (11/11) | The "water wheel": moves game elements up to the launcher. **Was a continuous servo** (`waterWheelServo`, EH servo 1) until 11/11, decision 056. Runs on plain power, BRAKE when stopped. Direction not checked yet: Intake Test step 2 |
| `nectarDetectorLeftSwitch` | Digital Device | Expansion Hub / digital port 0-1, **channel 1** (tested 11/6; channel 0 did not read) | (was `intakeNectarLeftSwitch`) goBILDA Micro Limit Switch (Bump Lever), **3103-0001-0002**, left side of the ball path. Either switch pressed = the **next ball to launch is a NECTAR** (lights turn purple in Main TeleOp). Pressed by a **NECTAR** (~3.6 in), not by POLLEN (~2.8 in). Code: `intake.isNectarDetected()`. Wiring set by `Intake.NECTAR_SWITCH_WIRING` (normally open / closed); check with Intake Test. Digital ports have 2 channels (n, n+1): if it never changes, try the other |
| `nectarDetectorRightSwitch` | Digital Device | Expansion Hub / digital port 2-3, **channel 3** (tested 11/6; channel 2 did not read) | (was `intakeNectarRightSwitch`) goBILDA Micro Limit Switch (Bump Lever), **3103-0001-0002**, right side of the ball path. Either switch pressed = the **next ball to launch is a NECTAR** (lights turn purple in Main TeleOp). Pressed by a **NECTAR** (~3.6 in), not by POLLEN (~2.8 in). Code: `intake.isNectarDetected()`. Wiring set by `Intake.NECTAR_SWITCH_WIRING` (normally open / closed); check with Intake Test. Digital ports have 2 channels (n, n+1): if it never changes, try the other |

## Launcher (`subsystems/Launcher.java`, issue #5)

| Config name | Device type | Hub / Port | Notes |
|---|---|---|---|
| `launcherMotor` | Motor (DcMotorEx) | Control Hub / motor port 2 | The flywheel. **goBILDA 5203 Series Yellow Jacket Motor, 5203-2402-0001: 6000 RPM, 1:1 (no gearbox), 28 encoder ticks per turn** (checked 11/23). Configure the exact goBILDA type in the Driver Station. Runs at a fixed power in `RUN_WITHOUT_ENCODER` (decision 032); the encoder is read for "READY" and telemetry |
| `launcherTriggerServo` | Servo | Expansion Hub / servo port 4 | Positional **gate** in front of the flywheel (decision 029): REST = in the way (blocks balls), FIRE = moved clear so the water wheel feeds balls through. Operator holds **Y**. Positions in `Launcher.java`: FIRE = REST + 45°. The servo itself must be in **SERVO mode** (set with the servo programmer), **not continuous**: until 11/30 it was continuous by mistake, so it stalled and got hot. Find REST with **Trigger Servo Test**. Model: confirm (the code assumes a goBILDA 2000 series, 270° over the SDK's range) |

## Camera (`subsystems/Camera.java`, issue #7, decisions 015, 016)

| Config name | Device type | Hub / Port | Notes |
|---|---|---|---|
| `limelight` | Limelight 3A | Control Hub / **USB 3.0 port** | ⚠️ **Must use the port labeled USB 3.0.** Mounted on turret. For distance math, measure and set in `Camera.java`: `CAMERA_MOUNT_TILT_DEGREES` (0 = faces forward; bench bot = 0), `CAMERA_HEIGHT_INCHES` (lens above floor, **not measured yet**), `TAG_HEIGHT_INCHES`. Limelight pipeline marker size = **3.25 in (82.55 mm)** |

## Turret (`subsystems/Turret.java`, issue #31, decisions 016, 017, 019, 021, 024)

| Config name | Device type | Hub / Port | Notes |
|---|---|---|---|
| `turretRotateServo` | **Continuous Rotation Servo** | Expansion Hub / servo port 0 | **goBILDA 2000 Series Dual Mode Servo, 25-3 Speed (2000-0025-0003)**, set to **continuous mode** with the goBILDA Servo Programmer (decision 021). Code sets its signal range to **1000–2000 µs** (goBILDA's continuous range). History: goBILDA 25-2 Torque → Axon MAX (10/14) → this (10/20) |
| `turretEncoder` | Motor (encoder only, never powered) | **Expansion Hub** / motor-encoder port 2 (motor port 2 stays empty) | ELC Encoder V2, **quadrature** output (decision 019): use the encoder's **"D" connector** (not "A" = analog). Configure the motor port with this name; the code only reads its encoder. Data sheet: 3.3–3.6 V (the hub's encoder port gives 3.3 V ✅), JST-PH 4-pin (same as the hub ✅), 4000 counts per revolution. ⚠️ Pin order isn't on the data sheet: use the cable that came with it and check "Encoder counts" changes when you turn it |
| `turretHomeSwitch` | Digital Device | Control Hub / digital port 0-1, **channel 1** (tested 11/6) | (was `turretForwardSwitch`) REV Magnetic Limit Switch: the turret's **home** sensor, not a stop (decisions 017, 033). At the switch the turret faces **robot forward**: the magnet is turret angle **0** = forward (`Turret.FORWARD_ANGLE_DEGREES = 0`, decisions 047, 048). The turret's own magnet was too weak to trigger it reliably, so a second magnet is fixed on the screw holding the first one (11/6). If it stops triggering, check that magnet and the gap to the switch |
| `turretHoodServo` | Servo | Control Hub / servo port 0 (planned, not wired yet) | Positional. Tilts the hood to aim the launch up/down. Limits in `Turret.java` (`HOOD_LOWEST/HIGHEST_POSITION`); find them with Turret Test (dpad up/down) |

## Flower Flipper (`subsystems/FlowerFlipper.java`, decision 024)

| Config name | Device type | Hub / Port | Notes |
|---|---|---|---|
| `flowerFlipperServo` | Servo | Expansion Hub / servo port 5 | Positional. Shakes back and forth between two positions. Positions and speed in `FlowerFlipper.java`; find them with Flower Flipper Test |

## Lights (`subsystems/Light.java`, decisions 018, 024)

| Config name | Device type | Hub / Port | Notes |
|---|---|---|---|
| `leftIndicatorLight` | Servo | Control Hub / servo port 3 | goBILDA RGB Indicator Light (3-pin servo plug; black wire toward the hub's ground mark). The "servo position" picks the color (see `Light.Color`). Was `indicatorLight` (Control Hub servo port 0, tested 10/24; moved to servo 3 on 11/5) |
| `rightIndicatorLight` | Servo | Expansion Hub / servo port 3 | Second goBILDA RGB Indicator Light |
