package com.campus.modules.ai.engine;

import com.campus.modules.ai.dto.AssistantActionDtos.OptionItem;
import com.campus.modules.ai.dto.AssistantQuery.Slots;
import com.campus.modules.reservation.dto.AvailabilityView;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class RoomBrowse {
    private static final String NO_BUILDING = "未标楼栋";
    private static final String NO_FLOOR = "未标楼层";
    private static final Pattern SELECTION = Pattern.compile(
            "^(?:(?:我想|想|我要|帮我|给我|就|只)?(?:查看|看|查|找|选)(?:一下|看|查|找)?)?"
                    + "(?:(第三教学楼|第四教学楼|[三四34]教|T[34]|[A-Z][A-Z0-9_-]*(?=的)|" + NO_BUILDING + ")(?:的)?)?"
                    + "(?:(?:第)?((?:[-负]?[0-9]{1,3}|[零一二三四五六七八九十两]{1,3})(?:楼|层)|" + NO_FLOOR + "))?"
                    + "(?:的)?(?:有哪些空教室|有空教室吗|空教室|有哪些|有吗)?[。？?！!]?$");

    private RoomBrowse() {}

    public record Selection(String buildingCode, boolean floorSpecified, Integer floorNo) {
        public Slots applyBuilding(Slots slots) {
            String building = buildingCode == null ? slots.building() : buildingCode;
            return new Slots(slots.date(), slots.start(), slots.duration(), slots.people(), slots.projector(),
                    NO_BUILDING.equals(building) ? null : building);
        }

        public boolean matches(Floor floor) {
            return (buildingCode == null || buildingCode.equals(floor.buildingCode()))
                    && (!floorSpecified || Objects.equals(floorNo, floor.floorNo()));
        }

        public String label() {
            return (buildingCode == null ? "" : buildingLabel(buildingCode))
                    + (floorSpecified ? floorLabel(floorNo) : "");
        }
    }

    public record Floor(String buildingCode, Integer floorNo) {
        public String label() {
            return buildingLabel(buildingCode) + " " + floorLabel(floorNo);
        }

        public String prompt() {
            return "查看" + buildingLabel(buildingCode) + "的" + floorLabel(floorNo);
        }
    }

    public static Selection parse(String text) {
        String compact = text.replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
        var match = SELECTION.matcher(compact);
        if (!match.matches() || match.group(1) == null && match.group(2) == null) return null;
        String building = switch (Objects.toString(match.group(1), "")) {
            case "" -> null;
            case "第三教学楼", "三教", "3教" -> "T3";
            case "第四教学楼", "四教", "4教" -> "T4";
            default -> match.group(1);
        };
        String floor = match.group(2);
        Integer floorNo = floor == null || NO_FLOOR.equals(floor) ? null
                : PortalIntentRules.cnToInt(floor.substring(0, floor.length() - 1).replace('负', '-'));
        return new Selection(building, floor != null, floorNo);
    }

    public static Map<Floor, List<AvailabilityView>> group(List<AvailabilityView> rooms) {
        return rooms.stream().collect(Collectors.groupingBy(
                view -> new Floor(
                        Objects.toString(view.room().buildingCode(), NO_BUILDING),
                        view.room().floorNo()),
                LinkedHashMap::new, Collectors.toList()));
    }

    public static List<OptionItem> options(Map<Floor, List<AvailabilityView>> floors) {
        return floors.entrySet().stream()
                .map(entry -> new OptionItem(entry.getKey().prompt(),
                        entry.getKey().label() + " · " + entry.getValue().size() + " 间"))
                .toList();
    }

    public static String buildingSummary(Map<Floor, List<AvailabilityView>> floors) {
        return floors.keySet().stream()
                .collect(Collectors.groupingBy(Floor::buildingCode, LinkedHashMap::new, Collectors.toList()))
                .entrySet().stream()
                .map(entry -> buildingLabel(entry.getKey()) + "："
                        + entry.getValue().stream().map(floor -> floorLabel(floor.floorNo()))
                        .collect(Collectors.joining("、")))
                .collect(Collectors.joining("\n"));
    }

    private static String buildingLabel(String code) {
        return switch (code) {
            case "T3" -> "三教";
            case "T4" -> "四教";
            default -> code;
        };
    }

    private static String floorLabel(Integer floorNo) {
        return floorNo == null ? NO_FLOOR : floorNo + " 楼";
    }
}
