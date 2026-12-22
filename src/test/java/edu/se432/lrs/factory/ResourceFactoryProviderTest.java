package edu.se432.lrs.factory;

import edu.se432.lrs.exception.ValidationException;
import edu.se432.lrs.model.ResourceType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResourceFactoryProviderTest {

    @ParameterizedTest
    @EnumSource(ResourceType.class)
    void everyTypeHasItsOwnFactory(ResourceType type) {
        ResourceFactory f = ResourceFactoryProvider.forType(type);
        assertEquals(type, f.getType());
        assertEquals(type, f.createResource().getType());
        assertSame(f, ResourceFactoryProvider.forType(type.name()));
    }

    @Test
    void concreteFactoryClasses() {
        assertInstanceOf(LaboratoryFactory.class, ResourceFactoryProvider.forType(ResourceType.LABORATORY));
        assertInstanceOf(ComputerWorkstationFactory.class,
                ResourceFactoryProvider.forType(ResourceType.COMPUTER_WORKSTATION));
        assertInstanceOf(ScientificEquipmentFactory.class,
                ResourceFactoryProvider.forType(ResourceType.SCIENTIFIC_EQUIPMENT));
        assertInstanceOf(MeetingRoomFactory.class, ResourceFactoryProvider.forType(ResourceType.MEETING_ROOM));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"SPACESHIP", "laboratory", "  "})
    void unknownCodeIsAValidationErrorOnType(String code) {
        ValidationException e = assertThrows(ValidationException.class, () -> ResourceFactoryProvider.forType(code));
        assertEquals(Map.of("type", "Choose a valid resource type."), e.getFieldErrors());
    }

    @Test
    void nullEnumIsAValidationErrorOnType() {
        assertThrows(ValidationException.class, () -> ResourceFactoryProvider.forType((ResourceType) null));
    }

    /**
     * The provider must be the only place that maps a type to a class: no {@code switch} on a
     * ResourceType and no {@code new Laboratory()} etc. anywhere else in the main code.
     */
    @Test
    void providerIsTheOnlyTypeSwitchInMainCode() throws IOException {
        Path main = Path.of(System.getProperty("basedir", "."), "src", "main", "java");
        Pattern typeSwitch = Pattern.compile("switch\\s*\\([^)]*\\b(type|getType\\(\\))\\s*\\)|case\\s+(LABORATORY|"
                + "COMPUTER_WORKSTATION|SCIENTIFIC_EQUIPMENT|MEETING_ROOM)\\b");
        Pattern construct = Pattern.compile("new\\s+(Laboratory|ComputerWorkstation|ScientificEquipment|MeetingRoom)\\s*\\(");
        List<String> offenders = new ArrayList<>();
        try (Stream<Path> files = Files.walk(main)) {
            for (Path p : files.filter(f -> f.toString().endsWith(".java")).toList()) {
                String file = p.getFileName().toString();
                String src = Files.readString(p);
                if (typeSwitch.matcher(src).find()) {
                    offenders.add(file + " (switch on type)");
                }
                if (construct.matcher(src).find() && !p.toString().contains("/factory/")) {
                    offenders.add(file + " (new <subclass>)");
                }
            }
        }
        assertTrue(offenders.isEmpty(), "Type mapping outside the factory package: " + offenders);
    }
}
