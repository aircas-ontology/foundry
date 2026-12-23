import com.aircas.ptr.foundry.ontology.aspect.FuncParam

import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.UUID

class SatelliteOrbitElements {
    String orbitElementId
    String satelliteId
    String epochUtc
    String referenceFrame
    Double semiMajorAxisKm
    Double eccentricity
    Double inclinationDeg
    Double raanDeg
    Double argumentOfPerigeeDeg
    Double meanAnomalyDeg
}

class PropagatedSatelliteState {
    String runId
    String satelliteId
    String orbitElementId
    String targetTime
    String referenceFrame
    Double xKm
    Double yKm
    Double zKm
    Double vxKmPerSec
    Double vyKmPerSec
    Double vzKmPerSec
}

class SatellitePropagationResult {
    String status
    String message
    List<PropagatedSatelliteState> propagatedStates
}

/**
 * 标准二体 Kepler 轨道外推。
 * 输入角度单位为度，半长轴单位为 km；输出位置为 km，速度为 km/s。
 */
class PropagateSatelliteOrbit {

    private static final double EARTH_MU_KM3_PER_SEC2 = 398600.4418d
    private static final double TWO_PI = 2.0d * Math.PI
    private static final int KEPLER_MAX_ITERATIONS = 50
    private static final double KEPLER_TOLERANCE = 1.0e-13d

    SatellitePropagationResult handle(
            @FuncParam(name = "satelliteId", description = "卫星业务编号，例如 SAT-001") String satelliteId,
            @FuncParam(name = "orbitElements", description = "单条经典六根数，角度单位为度、半长轴单位为 km") SatelliteOrbitElements orbitElements,
            @FuncParam(name = "targetTimes", description = "需要外推的 UTC ISO-8601 目标时间列表") List<String> targetTimes) {

        String validationError = validateInput(satelliteId, orbitElements, targetTimes)
        if (validationError != null) {
            return failure(validationError)
        }

        Instant epoch
        try {
            epoch = parseInstant(orbitElements.epochUtc)
        } catch (Exception ignored) {
            return failure("epochUtc 不是合法 UTC ISO-8601 时间：${orbitElements.epochUtc}")
        }

        double a = orbitElements.semiMajorAxisKm
        double e = orbitElements.eccentricity
        double inclination = Math.toRadians(orbitElements.inclinationDeg)
        double raan = Math.toRadians(orbitElements.raanDeg)
        double argumentOfPerigee = Math.toRadians(orbitElements.argumentOfPerigeeDeg)
        double meanAnomalyAtEpoch = Math.toRadians(orbitElements.meanAnomalyDeg)
        double meanMotion = Math.sqrt(EARTH_MU_KM3_PER_SEC2 / (a * a * a))
        String runId = UUID.randomUUID().toString()
        List<PropagatedSatelliteState> states = []

        for (String targetText : targetTimes) {
            if (!targetText?.trim()) {
                return failure("targetTimes 中不能包含空值")
            }
            Instant target
            try {
                target = parseInstant(targetText)
            } catch (Exception ignored) {
                return failure("目标时间不是合法 UTC ISO-8601 时间：${targetText}")
            }

            double deltaSeconds = Duration.between(epoch, target).toMillis() / 1000.0d
            double meanAnomaly = normalizeRadians(meanAnomalyAtEpoch + meanMotion * deltaSeconds)
            double eccentricAnomaly = solveKepler(meanAnomaly, e)

            double cosE = Math.cos(eccentricAnomaly)
            double sinE = Math.sin(eccentricAnomaly)
            double radius = a * (1.0d - e * cosE)
            double sqrtOneMinusESquared = Math.sqrt(1.0d - e * e)

            // 轨道平面（perifocal）中的位置和速度。
            double xPerifocal = a * (cosE - e)
            double yPerifocal = a * sqrtOneMinusESquared * sinE
            double velocityFactor = Math.sqrt(EARTH_MU_KM3_PER_SEC2 * a) / radius
            double vxPerifocal = -velocityFactor * sinE
            double vyPerifocal = velocityFactor * sqrtOneMinusESquared * cosE

            double[][] rotation = perifocalToInertial(raan, inclination, argumentOfPerigee)
            double[] position = multiply(rotation, xPerifocal, yPerifocal, 0.0d)
            double[] velocity = multiply(rotation, vxPerifocal, vyPerifocal, 0.0d)

            states.add(new PropagatedSatelliteState(
                    runId: runId,
                    satelliteId: satelliteId,
                    orbitElementId: orbitElements.orbitElementId,
                    targetTime: target.toString(),
                    referenceFrame: orbitElements.referenceFrame ?: "EME2000",
                    xKm: round(position[0], 6),
                    yKm: round(position[1], 6),
                    zKm: round(position[2], 6),
                    vxKmPerSec: round(velocity[0], 9),
                    vyKmPerSec: round(velocity[1], 9),
                    vzKmPerSec: round(velocity[2], 9)
            ))
        }

        return new SatellitePropagationResult(
                status: "SUCCESS",
                message: "使用标准二体 Kepler 模型完成轨道外推",
                propagatedStates: states
        )
    }

    private static String validateInput(String satelliteId, SatelliteOrbitElements elements, List<String> targetTimes) {
        if (!satelliteId?.trim()) return "satelliteId 不能为空"
        if (elements == null) return "orbitElements 不能为空"
        if (!elements.epochUtc?.trim()) return "orbitElements.epochUtc 不能为空"
        if (elements.semiMajorAxisKm == null || elements.semiMajorAxisKm <= 0.0d) return "semiMajorAxisKm 必须大于 0"
        if (elements.eccentricity == null || elements.eccentricity < 0.0d || elements.eccentricity >= 1.0d) return "eccentricity 必须在 [0, 1) 范围内"
        if (elements.inclinationDeg == null || elements.raanDeg == null || elements.argumentOfPerigeeDeg == null || elements.meanAnomalyDeg == null) {
            return "倾角、升交点赤经、近地点幅角和平近点角不能为空"
        }
        if (targetTimes == null || targetTimes.isEmpty()) return "targetTimes 不能为空"
        return null
    }

    private static double solveKepler(double meanAnomaly, double eccentricity) {
        double eccentricAnomaly = eccentricity < 0.8d ? meanAnomaly : Math.PI
        for (int i = 0; i < KEPLER_MAX_ITERATIONS; i++) {
            double residual = eccentricAnomaly - eccentricity * Math.sin(eccentricAnomaly) - meanAnomaly
            double derivative = 1.0d - eccentricity * Math.cos(eccentricAnomaly)
            double correction = residual / derivative
            eccentricAnomaly -= correction
            if (Math.abs(correction) < KEPLER_TOLERANCE) {
                return eccentricAnomaly
            }
        }
        throw new IllegalArgumentException("Kepler 方程在 ${KEPLER_MAX_ITERATIONS} 次迭代内未收敛")
    }

    private static Instant parseInstant(String value) {
        if (!value?.trim()) {
            throw new IllegalArgumentException("时间不能为空")
        }
        String text = value.trim()
        if (text ==~ /^-?\d+$/) {
            long epoch = Long.parseLong(text)
            return text.replace("-", "").length() <= 10
                    ? Instant.ofEpochSecond(epoch)
                    : Instant.ofEpochMilli(epoch)
        }
        try {
            return Instant.parse(text)
        } catch (Exception ignored) {
            LocalDateTime local = LocalDateTime.parse(
                    text,
                    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
            )
            return local.toInstant(ZoneOffset.UTC)
        }
    }

    private static double[][] perifocalToInertial(double raan, double inclination, double argumentOfPerigee) {
        double cosO = Math.cos(raan)
        double sinO = Math.sin(raan)
        double cosI = Math.cos(inclination)
        double sinI = Math.sin(inclination)
        double cosW = Math.cos(argumentOfPerigee)
        double sinW = Math.sin(argumentOfPerigee)

        return [
                [cosO * cosW - sinO * sinW * cosI, -cosO * sinW - sinO * cosW * cosI, sinO * sinI],
                [sinO * cosW + cosO * sinW * cosI, -sinO * sinW + cosO * cosW * cosI, -cosO * sinI],
                [sinW * sinI, cosW * sinI, cosI]
        ] as double[][]
    }

    private static double[] multiply(double[][] matrix, double x, double y, double z) {
        return [
                matrix[0][0] * x + matrix[0][1] * y + matrix[0][2] * z,
                matrix[1][0] * x + matrix[1][1] * y + matrix[1][2] * z,
                matrix[2][0] * x + matrix[2][1] * y + matrix[2][2] * z
        ] as double[]
    }

    private static double normalizeRadians(double value) {
        double normalized = value % TWO_PI
        return normalized < 0.0d ? normalized + TWO_PI : normalized
    }

    private static double round(double value, int scale) {
        double factor = Math.pow(10.0d, scale)
        return Math.round(value * factor) / factor
    }

    private static SatellitePropagationResult failure(String message) {
        return new SatellitePropagationResult(
                status: "ERROR",
                message: message,
                propagatedStates: []
        )
    }
}
