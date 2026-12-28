package com.jvprz.spectrobesreforged.common.feature.excavation;

import com.google.gson.JsonParser;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** Shared manifest for registrations, geology, client models and generation checks. */
public final class ExcavationDeposits {

    public record Deposit(String id, String host, String element, String grade, int terrain, int rock) {
        public boolean fossil() {
            return !element.isEmpty();
        }

        /** Only combinations used by natural world generation belong in the creative inventory. */
        public boolean naturalFossil() {
            return (
                fossil() &&
                element.equals(
                    switch (host) {
                        case "frozen" -> "flash";
                        case "muddy" -> "aurora";
                        default -> "corona";
                    }
                )
            );
        }

        public String rawId() {
            String prefix = switch (host) {
                case "frozen" -> "ice";
                case "sandy" -> "sand";
                case "red_sandy" -> "red_sand";
                case "muddy" -> "mud";
                default -> throw new IllegalArgumentException(host);
            };
            return prefix + "_raw_" + (fossil() ? element + "_fossil" : grade + "_mineral");
        }

        public int contentOrder() {
            return fossil()
                ? switch (element) {
                      case "corona" -> 0;
                      case "aurora" -> 1;
                      default -> 2;
                  }
                : switch (grade) {
                      case "c" -> 3;
                      case "b" -> 4;
                      case "a" -> 5;
                      default -> 6;
                  };
        }

        public int hostOrder() {
            return switch (host) {
                case "frozen" -> 0;
                case "sandy" -> 1;
                case "red_sandy" -> 2;
                default -> 3;
            };
        }
    }

    private static final List<Deposit> ALL = load();

    /** Deposits removed in 1.x (never generated), mapped to what their terrain actually holds. */
    public static final Map<String, String> RETIRED_BLOCKS = Map.ofEntries(
        Map.entry("frozen_c_mineral_ore", "frozen_flashium_ore"),
        Map.entry("frozen_b_mineral_ore", "frozen_flashium_ore"),
        Map.entry("frozen_a_mineral_ore", "frozen_flashium_ore"),
        Map.entry("frozen_a_plus_mineral_ore", "frozen_flashium_ore"),
        Map.entry("sandy_c_mineral_ore", "sandy_coronium_ore"),
        Map.entry("sandy_b_mineral_ore", "sandy_coronium_ore"),
        Map.entry("sandy_a_mineral_ore", "sandy_coronium_ore"),
        Map.entry("sandy_a_plus_mineral_ore", "sandy_coronium_ore"),
        Map.entry("muddy_c_mineral_ore", "muddy_aurorium_ore"),
        Map.entry("muddy_b_mineral_ore", "muddy_aurorium_ore"),
        Map.entry("muddy_a_mineral_ore", "muddy_aurorium_ore"),
        Map.entry("muddy_a_plus_mineral_ore", "muddy_aurorium_ore"),
        Map.entry("red_sandy_c_mineral_ore", "red_sandy_coronium_ore"),
        Map.entry("red_sandy_b_mineral_ore", "red_sandy_coronium_ore"),
        Map.entry("red_sandy_a_mineral_ore", "red_sandy_coronium_ore"),
        Map.entry("red_sandy_a_plus_mineral_ore", "red_sandy_coronium_ore"),
        Map.entry("frozen_corona_fossil_ore", "frozen_flash_fossil_ore"),
        Map.entry("frozen_aurora_fossil_ore", "frozen_flash_fossil_ore"),
        Map.entry("sandy_aurora_fossil_ore", "sandy_corona_fossil_ore"),
        Map.entry("sandy_flash_fossil_ore", "sandy_corona_fossil_ore"),
        Map.entry("red_sandy_aurora_fossil_ore", "red_sandy_corona_fossil_ore"),
        Map.entry("red_sandy_flash_fossil_ore", "red_sandy_corona_fossil_ore"),
        Map.entry("muddy_corona_fossil_ore", "muddy_aurora_fossil_ore"),
        Map.entry("muddy_flash_fossil_ore", "muddy_aurora_fossil_ore")
    );

    /** Raw specimens of the retired deposits; block items follow {@link #RETIRED_BLOCKS}. */
    public static final Map<String, String> RETIRED_RAWS = Map.ofEntries(
        Map.entry("ice_raw_c_mineral", "ice_raw_flashium_mineral"),
        Map.entry("ice_raw_b_mineral", "ice_raw_flashium_mineral"),
        Map.entry("ice_raw_a_mineral", "ice_raw_flashium_mineral"),
        Map.entry("ice_raw_a_plus_mineral", "ice_raw_flashium_mineral"),
        Map.entry("sand_raw_c_mineral", "sand_raw_coronium_mineral"),
        Map.entry("sand_raw_b_mineral", "sand_raw_coronium_mineral"),
        Map.entry("sand_raw_a_mineral", "sand_raw_coronium_mineral"),
        Map.entry("sand_raw_a_plus_mineral", "sand_raw_coronium_mineral"),
        Map.entry("mud_raw_c_mineral", "mud_raw_aurorium_mineral"),
        Map.entry("mud_raw_b_mineral", "mud_raw_aurorium_mineral"),
        Map.entry("mud_raw_a_mineral", "mud_raw_aurorium_mineral"),
        Map.entry("mud_raw_a_plus_mineral", "mud_raw_aurorium_mineral"),
        Map.entry("red_sand_raw_c_mineral", "red_sand_raw_coronium_mineral"),
        Map.entry("red_sand_raw_b_mineral", "red_sand_raw_coronium_mineral"),
        Map.entry("red_sand_raw_a_mineral", "red_sand_raw_coronium_mineral"),
        Map.entry("red_sand_raw_a_plus_mineral", "red_sand_raw_coronium_mineral"),
        Map.entry("ice_raw_corona_fossil", "ice_raw_flash_fossil"),
        Map.entry("ice_raw_aurora_fossil", "ice_raw_flash_fossil"),
        Map.entry("sand_raw_aurora_fossil", "sand_raw_corona_fossil"),
        Map.entry("sand_raw_flash_fossil", "sand_raw_corona_fossil"),
        Map.entry("red_sand_raw_aurora_fossil", "red_sand_raw_corona_fossil"),
        Map.entry("red_sand_raw_flash_fossil", "red_sand_raw_corona_fossil"),
        Map.entry("mud_raw_corona_fossil", "mud_raw_aurora_fossil"),
        Map.entry("mud_raw_flash_fossil", "mud_raw_aurora_fossil")
    );

    private ExcavationDeposits() {}

    public static List<Deposit> all() {
        return ALL;
    }

    public static Optional<Deposit> find(String id) {
        return ALL.stream()
            .filter(d -> d.id().equals(id))
            .findFirst();
    }

    private static List<Deposit> load() {
        var entries = new ArrayList<Deposit>();
        try (
            var stream = ExcavationDeposits.class.getResourceAsStream(
                "/data/spectrobesreforged/excavation_deposits.json"
            )
        ) {
            if (stream == null) throw new IllegalStateException("Missing excavation deposits");
            var json = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonArray();
            for (var entry : json) {
                var d = entry.getAsJsonObject();
                entries.add(
                    new Deposit(
                        d.get("id").getAsString(),
                        d.get("host").getAsString(),
                        d.get("element").getAsString(),
                        d.get("grade").getAsString(),
                        d.get("terrain").getAsInt(),
                        d.get("rock").getAsInt()
                    )
                );
            }
        } catch (Exception exception) {
            throw new IllegalStateException("Cannot load excavation deposits", exception);
        }
        return List.copyOf(entries);
    }
}
