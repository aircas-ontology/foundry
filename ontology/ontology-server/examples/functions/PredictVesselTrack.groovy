import com.aircas.ptr.foundry.ontology.aspect.FuncParam

import java.time.Duration
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.UUID

class VesselTrackPoint {
    String trackPointId
    String vesselId
    String observedAt
    Double longitude
    Double latitude
}

class PredictedVesselTrackPoint {
    String runId
    String vesselId
    String targetTime
    Double longitude
    Double latitude
}

class TimedVesselTrackPoint {
    VesselTrackPoint point
    Instant time
}

class VesselTrackPredictionResult {
    String status
    String message
    List<PredictedVesselTrackPoint> predictedTrackPoints
}

/**
 * 使用最后两个有效历史点进行恒速线性外推。
 * 经度按 [-180, 180) 归一化，纬度限制在 [-90, 90]。
 */
class PredictVesselTrack {

    VesselTrackPredictionResult handle(
            @FuncParam(name = "vesselId", description = "舰船业务编号，例如 VES-001") String vesselId,
            @FuncParam(name = "trackPoints", description = "按 observedAt 表示观测时间的历史轨迹点列表，至少两个有效点") List<VesselTrackPoint> trackPoints,
            @FuncParam(name = "targetTimes", description = "需要预测的 UTC ISO-8601 目标时间列表") List<String> targetTimes) {

        if (!vesselId?.trim()) {
            return failure("vesselId 不能为空")
        }
        if (trackPoints == null) {
            return failure("trackPoints 不能为空")
        }
        if (targetTimes == null || targetTimes.isEmpty()) {
            return failure("targetTimes 不能为空")
        }

        List<TimedVesselTrackPoint> valid = []
        for (VesselTrackPoint point : trackPoints) {
            if (point == null || point.longitude == null || point.latitude == null || !point.observedAt?.trim()) {
                continue
            }
            try {
                valid.add(new TimedVesselTrackPoint(
                        point: point,
                        time: parseInstant(point.observedAt)
                ))
            } catch (Exception ignored) {
                return failure("历史点 observedAt 不是合法 UTC ISO-8601 时间：${point.observedAt}")
            }
        }
        valid.sort { TimedVesselTrackPoint a, TimedVesselTrackPoint b -> a.time <=> b.time }
        if (valid.size() < 2) {
            return failure("历史轨迹点不足，至少需要两个包含时间和坐标的有效点")
        }

        TimedVesselTrackPoint previous = valid[valid.size() - 2]
        TimedVesselTrackPoint latest = valid[valid.size() - 1]
        VesselTrackPoint p0 = previous.point
        VesselTrackPoint p1 = latest.point
        Instant t0 = previous.time
        Instant t1 = latest.time
        double intervalSeconds = Duration.between(t0, t1).toMillis() / 1000.0d
        if (intervalSeconds <= 0.0d) {
            return failure("最后两个历史点的 observedAt 必须严格递增")
        }

        double longitudeRate = shortestLongitudeDelta(p0.longitude, p1.longitude) / intervalSeconds
        double latitudeRate = (p1.latitude - p0.latitude) / intervalSeconds
        String runId = UUID.randomUUID().toString()
        List<PredictedVesselTrackPoint> predictions = []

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
            double secondsFromLatest = Duration.between(t1, target).toMillis() / 1000.0d
            if (secondsFromLatest < 0.0d) {
                return failure("目标时间不能早于最后一个历史点：${targetText}")
            }
            predictions.add(new PredictedVesselTrackPoint(
                    runId: runId,
                    vesselId: vesselId,
                    targetTime: target.toString(),
                    longitude: round(normalizeLongitude(p1.longitude + longitudeRate * secondsFromLatest), 6),
                    latitude: round(clamp(p1.latitude + latitudeRate * secondsFromLatest, -90.0d, 90.0d), 6)
            ))
        }

        return new VesselTrackPredictionResult(
                status: "SUCCESS",
                message: "使用最后两个有效历史点完成恒速线性外推",
                predictedTrackPoints: predictions
        )
    }

    private static VesselTrackPredictionResult failure(String message) {
        return new VesselTrackPredictionResult(
                status: "ERROR",
                message: message,
                predictedTrackPoints: []
        )
    }

    private static double shortestLongitudeDelta(double from, double to) {
        double delta = to - from
        while (delta >= 180.0d) delta -= 360.0d
        while (delta < -180.0d) delta += 360.0d
        return delta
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

    private static double normalizeLongitude(double value) {
        double normalized = value
        while (normalized >= 180.0d) normalized -= 360.0d
        while (normalized < -180.0d) normalized += 360.0d
        return normalized
    }

    private static double clamp(double value, double minimum, double maximum) {
        return Math.max(minimum, Math.min(maximum, value))
    }

    private static double round(double value, int scale) {
        double factor = Math.pow(10.0d, scale)
        return Math.round(value * factor) / factor
    }
}
